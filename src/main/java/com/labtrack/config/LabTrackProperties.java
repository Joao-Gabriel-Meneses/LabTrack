package com.labtrack.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "labtrack")
public class LabTrackProperties {
    private final Custody custody = new Custody();
    private final Run run = new Run();
    private final Retry reagent = new Retry();
    private final Retry transition = new Retry();
    private boolean seedEnabled = false;

    public Custody getCustody() { return custody; }
    public Run getRun() { return run; }
    public Retry getReagent() { return reagent; }
    public Retry getTransition() { return transition; }
    public boolean isSeedEnabled() { return seedEnabled; }
    public void setSeedEnabled(boolean seedEnabled) { this.seedEnabled = seedEnabled; }

    public static class Custody {
        private String genesisSalt = "";
        public String getGenesisSalt() { return genesisSalt; }
        public void setGenesisSalt(String genesisSalt) { this.genesisSalt = genesisSalt; }
    }

    public static class Run {
        private String positiveControlWell = "H12";
        private String negativeControlWell = "G12";
        private int maxPerLab = 40;
        public String getPositiveControlWell() { return positiveControlWell; }
        public void setPositiveControlWell(String v) { this.positiveControlWell = v; }
        public String getNegativeControlWell() { return negativeControlWell; }
        public void setNegativeControlWell(String v) { this.negativeControlWell = v; }
        public int getMaxPerLab() { return maxPerLab; }
        public void setMaxPerLab(int maxPerLab) { this.maxPerLab = maxPerLab; }
    }

    public static class Retry {
        private int maxAttempts = 8;
        public int getMaxAttempts() { return maxAttempts; }
        public void setMaxAttempts(int maxAttempts) { this.maxAttempts = maxAttempts; }
    }
}
