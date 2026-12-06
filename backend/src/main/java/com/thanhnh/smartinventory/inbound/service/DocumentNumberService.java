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

    private String suffix() {
        return String.format("%04d", ThreadLocalRandom.current().nextInt(0, 10000));
    }
}
