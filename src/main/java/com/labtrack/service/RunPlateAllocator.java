package com.labtrack.service;

import com.labtrack.config.LabTrackProperties;
import com.labtrack.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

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
        throw new UnsupportedOperationException("TAREFA 2 não implementada");
    }
}
