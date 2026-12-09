package com.labtrack.service;

public record LabTurnaround(String labCode, int samples, long medianMinutes, long p90Minutes, int withinSla) {
}
