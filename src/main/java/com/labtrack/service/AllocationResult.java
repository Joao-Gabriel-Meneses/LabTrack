package com.labtrack.service;

import java.util.List;

public record AllocationResult(String runCode, List<SlotView> slots, List<String> overflowSampleCodes) {
}
