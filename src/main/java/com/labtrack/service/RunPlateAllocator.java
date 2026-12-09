package com.labtrack.service;

import com.labtrack.config.LabTrackProperties;
import com.labtrack.domain.Barcode;
import com.labtrack.domain.BarcodeRestriction;
import com.labtrack.domain.ControlType;
import com.labtrack.domain.Priority;
import com.labtrack.domain.RunSlot;
import com.labtrack.domain.Sample;
import com.labtrack.domain.SampleStatus;
import com.labtrack.domain.SequencingRun;
import com.labtrack.exception.BusinessException;
import com.labtrack.exception.NotFoundException;
import com.labtrack.repository.*;
import com.labtrack.service.apoio.MinCostFlow;
import com.labtrack.util.FlowGraph;
import com.labtrack.util.WellLayout;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

@Service
public class RunPlateAllocator {
    public static final String ALLOCATOR_ACTOR = "ALLOCATOR";

    private final SequencingRunRepository runs;
    private final SampleRepository samples;
    private final RunSlotRepository slots;
    private final BarcodeRepository barcodes;
    private final BarcodeRestrictionRepository restrictions;
    private final StatusWriter statusWriter;
    private final LabTrackProperties props;

    @PersistenceContext
    private EntityManager em;

    public RunPlateAllocator(SequencingRunRepository runs, SampleRepository samples, RunSlotRepository slots,
                             BarcodeRepository barcodes, BarcodeRestrictionRepository restrictions,
                             StatusWriter statusWriter, LabTrackProperties props) {
        this.runs = runs;
        this.samples = samples;
        this.slots = slots;
        this.barcodes = barcodes;
        this.restrictions = restrictions;
        this.statusWriter = statusWriter;
        this.props = props;
    }

    @Transactional
    public AllocationResult allocate(String runCode, List<Long> sampleIds) {
        SequencingRun run = runs.findByCode(runCode).orElseThrow(() -> new NotFoundException("Corrida", runCode));
        if (em != null) {
            em.lock(run, LockModeType.PESSIMISTIC_WRITE);
        }
        if (slots.countByRunId(run.getId()) > 0) {
            throw new BusinessException("RUN_ALREADY_ALLOCATED");
        }
        if (sampleIds == null || sampleIds.isEmpty()) {
            throw new BusinessException("EMPTY_ALLOCATION");
        }
        Set<Long> unique = new HashSet<>();
        for (Long id : sampleIds) {
            if (!unique.add(id)) {
                throw new BusinessException("DUPLICATE_SAMPLE");
            }
        }
        if (unique.contains(null)) {
            throw new NotFoundException("Amostra", null);
        }

        // Bloqueia as amostras em ordem crescente de id antes de ler o status.
        List<Sample> loaded = new ArrayList<>();
        for (Long id : new TreeSet<>(unique)) {
            loaded.add(samples.lockById(id).orElseThrow(() -> new NotFoundException("Amostra", id)));
        }
        for (Sample s : loaded) {
            if (s.getStatus() != SampleStatus.RECEBIDA) {
                throw new BusinessException("SAMPLE_NOT_RECEIVED");
            }
        }

        List<Barcode> free = new ArrayList<>();
        for (Barcode b : barcodes.findAllByOrderByPositionAsc()) {
            if (!b.isBlocked()) {
                free.add(b);
            }
        }
        if (free.size() < 2) {
            throw new BusinessException("BARCODES_EXHAUSTED");
        }

        int positiveWell = WellLayout.indexOf(props.getRun().getPositiveControlWell());
        int negativeWell = WellLayout.indexOf(props.getRun().getNegativeControlWell());
        List<Integer> freeWells = new ArrayList<>();
        for (int i = 0; i < WellLayout.SIZE; i++) {
            if (i != positiveWell && i != negativeWell) {
                freeWells.add(i);
            }
        }

        List<Sample> ordered = new ArrayList<>(loaded);
        ordered.sort(Sample.PRIORITY_ORDER);

        Map<Long, Set<String>> forbidden = new HashMap<>();
        for (BarcodeRestriction r : restrictions.findBySampleIdIn(unique)) {
            forbidden.computeIfAbsent(r.getSample().getId(), k -> new HashSet<>()).add(r.getBarcodeCode());
        }

        Plan plan = solve(ordered, free, forbidden, freeWells.size(), props.getRun().getMaxPerLab());
        if (plan.controlBarcodes[0] == null || plan.controlBarcodes[1] == null) {
            throw new BusinessException("BARCODES_EXHAUSTED");
        }

        List<RunSlot> toSave = new ArrayList<>();
        List<Sample> chosen = new ArrayList<>();
        List<String> overflow = new ArrayList<>();
        int w = 0;
        for (Sample s : ordered) {
            String bc = plan.sampleBarcodes.get(s);
            if (bc == null) {
                overflow.add(s.getCode());
                continue;
            }
            int idx = freeWells.get(w++);
            toSave.add(RunSlot.forSample(run, idx, WellLayout.wellName(idx), s, bc));
            chosen.add(s);
        }
        toSave.add(RunSlot.forControl(run, positiveWell, WellLayout.wellName(positiveWell), ControlType.POSITIVO,
                plan.controlBarcodes[0]));
        toSave.add(RunSlot.forControl(run, negativeWell, WellLayout.wellName(negativeWell), ControlType.NEGATIVO,
                plan.controlBarcodes[1]));
        toSave.sort(Comparator.comparingInt(RunSlot::getWellIndex));
        slots.saveAll(toSave);

        for (Sample s : chosen) {
            statusWriter.apply(s, SampleStatus.ALOCADA, ALLOCATOR_ACTOR);
        }

        List<SlotView> views = new ArrayList<>(toSave.size());
        for (RunSlot slot : toSave) {
            views.add(new SlotView(slot.getWell(), slot.getWellIndex(),
                    slot.getSample() == null ? null : slot.getSample().getCode(),
                    slot.getControlType() == null ? null : slot.getControlType().name(),
                    slot.getBarcode()));
        }
        return new AllocationResult(runCode, List.copyOf(views), List.copyOf(overflow));
    }

    private record Plan(Map<Sample, String> sampleBarcodes, String[] controlBarcodes) {
    }

    /**
     * Fluxo de custo mínimo: S -> P (poços livres) -> laboratório (limite) -> amostra -> barcode -> T,
     * e S -> controle -> barcode. Pesos lexicográficos: controles >> urgentes >> total >> ordem de prioridade.
     */
    private static Plan solve(List<Sample> ordered, List<Barcode> free, Map<Long, Set<String>> forbidden,
                              int wells, int maxPerLab) {
        int n = ordered.size();
        long tie = (long) n * n + 1;
        long urgentWeight = tie * (n + 1);
        long controlWeight = urgentWeight * (n + 1);

        Map<Object, Integer> labIndex = new LinkedHashMap<>();
        for (Sample s : ordered) {
            labIndex.putIfAbsent(labKey(s), labIndex.size());
        }
        int labs = labIndex.size();
        int source = 0;
        int plate = 1;
        int labBase = 2;
        int sampleBase = labBase + labs;
        int controlBase = sampleBase + n;
        int barcodeBase = controlBase + 2;
        int sink = barcodeBase + free.size();
        FlowGraph g = new FlowGraph(sink + 1);

        g.addEdge(source, plate, Math.max(0, wells), 0);
        for (int i = 0; i < labs; i++) {
            g.addEdge(plate, labBase + i, Math.max(0, maxPerLab), 0);
        }
        List<List<int[]>> sampleEdges = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            Sample s = ordered.get(i);
            long weight = (s.getPriority() == Priority.URGENTE ? urgentWeight : 0) + tie - i;
            g.addEdge(labBase + labIndex.get(labKey(s)), sampleBase + i, 1, -weight);
            Set<String> banned = forbidden.getOrDefault(s.getId(), Set.of());
            List<int[]> edges = new ArrayList<>();
            for (int b = 0; b < free.size(); b++) {
                Barcode bc = free.get(b);
                if (bc.getChemistry().accepts(s.getProtocol()) && !banned.contains(bc.getCode())) {
                    edges.add(new int[]{g.addEdge(sampleBase + i, barcodeBase + b, 1, 0), b});
                }
            }
            sampleEdges.add(edges);
        }
        List<List<int[]>> controlEdges = new ArrayList<>(2);
        for (int c = 0; c < 2; c++) {
            g.addEdge(source, controlBase + c, 1, -controlWeight);
            List<int[]> edges = new ArrayList<>();
            for (int b = 0; b < free.size(); b++) {
                edges.add(new int[]{g.addEdge(controlBase + c, barcodeBase + b, 1, 0), b});
            }
            controlEdges.add(edges);
        }
        for (int b = 0; b < free.size(); b++) {
            g.addEdge(barcodeBase + b, sink, 1, 0);
        }

        MinCostFlow.solve(g, source, sink, Long.MAX_VALUE, true);

        Map<Sample, String> sampleBarcodes = new HashMap<>();
        for (int i = 0; i < n; i++) {
            String code = assigned(g, sampleEdges.get(i), free);
            if (code != null) {
                sampleBarcodes.put(ordered.get(i), code);
            }
        }
        String[] controls = {assigned(g, controlEdges.get(0), free), assigned(g, controlEdges.get(1), free)};
        return new Plan(sampleBarcodes, controls);
    }

    private static String assigned(FlowGraph g, List<int[]> edges, List<Barcode> free) {
        for (int[] e : edges) {
            if (g.edge(e[0]).flow() > 0) {
                return free.get(e[1]).getCode();
            }
        }
        return null;
    }

    private static Object labKey(Sample s) {
        Object id = s.getLaboratory().getId();
        return id != null ? id : s.getLaboratory();
    }
}
