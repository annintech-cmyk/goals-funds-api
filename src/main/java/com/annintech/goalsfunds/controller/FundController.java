package com.annintech.goalsfunds.controller;

import com.annintech.goalsfunds.dto.FundRequest;
import com.annintech.goalsfunds.dto.FundResponse;
import com.annintech.goalsfunds.service.FundService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * CRUD for funds:
 *   POST   /api/funds            create (also triggers the async notification)
 *   GET    /api/funds            list all
 *   GET    /api/funds/{fundId}   get one
 *   PUT    /api/funds/{fundId}   update
 *   DELETE /api/funds/{fundId}   delete
 */
@RestController
@RequestMapping("/api/funds")
public class FundController {

    private final FundService fundService;

    public FundController(FundService fundService) {
        this.fundService = fundService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FundResponse create(@Valid @RequestBody FundRequest request) {
        return fundService.create(request);
    }

    @GetMapping
    public List<FundResponse> findAll() {
        return fundService.findAll();
    }

    @GetMapping("/{fundId}")
    public FundResponse findById(@PathVariable Long fundId) {
        return fundService.findById(fundId);
    }

    @PutMapping("/{fundId}")
    public FundResponse update(@PathVariable Long fundId, @Valid @RequestBody FundRequest request) {
        return fundService.update(fundId, request);
    }

    @DeleteMapping("/{fundId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long fundId) {
        fundService.delete(fundId);
    }
}
