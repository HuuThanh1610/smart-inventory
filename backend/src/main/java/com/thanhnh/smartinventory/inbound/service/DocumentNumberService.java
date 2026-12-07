package com.thanhnh.smartinventory.inbound.service;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class DocumentNumberService {

    private static final DateTimeFormatter DAY = DateTimeFormatter.BASIC_ISO_DATE;

    public String nextPoNumber() {
        return "PO-" + DAY.format(LocalDate.now()) + "-" + suffix();
    }

    public String nextGrnNumber() {
        return "GRN-" + DAY.format(LocalDate.now()) + "-" + suffix();
    }

    public String nextBatchNumber() {
        return "BATCH-" + DAY.format(LocalDate.now()) + "-" + suffix();
    }

    public String nextTransferNumber() {
        return "TRF-" + DAY.format(LocalDate.now()) + "-" + suffix();
    }

    public String nextSoNumber() {
        return "SO-" + DAY.format(LocalDate.now()) + "-" + suffix();
    }

    public String nextPickNumber() {
        return "PCK-" + DAY.format(LocalDate.now()) + "-" + suffix();
    }

    public String nextPackNumber() {
        return "PAK-" + DAY.format(LocalDate.now()) + "-" + suffix();
    }

    public String nextShipmentNumber() {
        return "SHP-" + DAY.format(LocalDate.now()) + "-" + suffix();
    }

    public String nextRmaNumber() {
        return "RMA-" + DAY.format(LocalDate.now()) + "-" + suffix();
    }

    public String nextCycleCountNumber() {
        return "CC-" + DAY.format(LocalDate.now()) + "-" + suffix();
    }

    private String suffix() {
        return String.format("%04d", ThreadLocalRandom.current().nextInt(0, 10000));
    }
}
