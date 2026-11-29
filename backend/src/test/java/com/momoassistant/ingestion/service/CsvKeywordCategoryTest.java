package com.momoassistant.ingestion.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CsvKeywordCategoryTest {

    @Test
    void mapsCommonMerchants() {
        assertEquals("TRANSPORT", CsvImportService.keywordCategory("GRAB*TRIP 1234"));
        assertEquals("FOOD", CsvImportService.keywordCategory("ShopeeFood don hang 889"));
        assertEquals("SHOPPING", CsvImportService.keywordCategory("Thanh toan Shopee"));
        assertEquals("BILLS", CsvImportService.keywordCategory("Thanh toán tiền điện T11"));
        assertEquals("BEVERAGE", CsvImportService.keywordCategory("Highlands Coffee Q1"));
        assertEquals("OTHER", CsvImportService.keywordCategory("Chuyen tien cho NGUYEN VAN A"));
        assertEquals("OTHER", CsvImportService.keywordCategory(null));
    }
}
