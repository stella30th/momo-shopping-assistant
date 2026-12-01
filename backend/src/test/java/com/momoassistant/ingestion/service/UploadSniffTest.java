package com.momoassistant.ingestion.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

class UploadSniffTest {

    @Test
    void recognisesSamplePhotosWithoutAContentType() throws Exception {
        Path samples = Path.of("..", "docs", "samples", "receipts");
        assertEquals("image/jpeg", UploadStorage.sniff(Files.readAllBytes(samples.resolve("Shopee/sample_shopee_1.jpg"))));
        assertEquals("image/png",
                UploadStorage.sniff(Files.readAllBytes(samples.resolve("Hóa đơn xuất kho & GTGT/sample_1.png"))));
    }

    @Test
    void heicAndUnknownBytes() {
        byte[] heic = {0, 0, 0, 24, 'f', 't', 'y', 'p', 'h', 'e', 'i', 'c'};
        assertEquals("image/heic", UploadStorage.sniff(heic));
        assertEquals("", UploadStorage.sniff("hello world!".getBytes()));
    }
}
