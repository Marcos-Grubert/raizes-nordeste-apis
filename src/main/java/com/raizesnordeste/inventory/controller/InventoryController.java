package com.raizesnordeste.inventory.controller;

import com.raizesnordeste.inventory.dto.AdjustInventoryRequest;
import com.raizesnordeste.inventory.dto.CreateInventoryRequest;
import com.raizesnordeste.inventory.dto.InventoryResponse;
import com.raizesnordeste.inventory.dto.UpdateInventoryRequest;
import com.raizesnordeste.inventory.service.InventoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inventories")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    public record DeleteResponse(String message) {}

    @PostMapping
    public ResponseEntity<InventoryResponse> create(@Valid @RequestBody CreateInventoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(inventoryService.create(request));
    }

    @GetMapping
    public ResponseEntity<List<InventoryResponse>> findAll(@RequestParam(required = false) Long unitId) {
        return ResponseEntity.ok(inventoryService.findAll(unitId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<InventoryResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(inventoryService.findById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<InventoryResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateInventoryRequest request
    ) {
        return ResponseEntity.ok(inventoryService.update(id, request));
    }

    @PatchMapping("/{id}/adjust")
    public ResponseEntity<InventoryResponse> adjust(
            @PathVariable Long id,
            @Valid @RequestBody AdjustInventoryRequest request
    ) {
        return ResponseEntity.ok(inventoryService.adjust(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<DeleteResponse> delete(@PathVariable Long id) {
        return ResponseEntity.ok(new DeleteResponse(inventoryService.delete(id)));
    }
}