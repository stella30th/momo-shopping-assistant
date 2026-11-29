package com.momoassistant.ingestion.controller;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.momoassistant.common.security.CurrentUser;
import com.momoassistant.ingestion.dto.CsvDtos.ConfirmRequest;
import com.momoassistant.ingestion.dto.CsvDtos.CsvPreview;
import com.momoassistant.ingestion.dto.CsvDtos.ImportResult;
import com.momoassistant.ingestion.dto.CsvDtos.NormalizeRequest;
import com.momoassistant.ingestion.dto.CsvDtos.NormalizeResult;
import com.momoassistant.ingestion.service.CsvImportService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/imports/csv")
@RequiredArgsConstructor
public class CsvImportController {

    private final CsvImportService csv;

    /** Parses the file and guesses the header row and columns. Nothing is saved. */
    @PostMapping(value = "/preview", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CsvPreview preview(@RequestPart("file") MultipartFile file) {
        return csv.preview(file);
    }

    /** Applies the column mapping, flags duplicates and suggests categories. Nothing is saved. */
    @PostMapping("/normalize")
    public NormalizeResult normalize(@Valid @RequestBody NormalizeRequest req) {
        return csv.normalize(CurrentUser.id(), req);
    }

    @PostMapping("/confirm")
    public ImportResult confirm(@Valid @RequestBody ConfirmRequest req) {
        return csv.confirm(CurrentUser.id(), req);
    }
}
