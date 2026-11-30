package com.raizesnordeste.inventory.service;

import com.raizesnordeste.inventory.dto.AdjustInventoryRequest;
import com.raizesnordeste.inventory.dto.CreateInventoryRequest;
import com.raizesnordeste.inventory.dto.InventoryResponse;
import com.raizesnordeste.inventory.dto.UpdateInventoryRequest;
import com.raizesnordeste.inventory.model.Inventory;
import com.raizesnordeste.inventory.repository.InventoryRepository;
import com.raizesnordeste.product.model.Product;
import com.raizesnordeste.product.repository.ProductRepository;
import com.raizesnordeste.unit.model.Unit;
import com.raizesnordeste.unit.repository.UnitRepository;
import com.raizesnordeste.user.model.User;
import com.raizesnordeste.user.model.UserRole;
import com.raizesnordeste.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final UnitRepository unitRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public InventoryService(
            InventoryRepository inventoryRepository,
            UnitRepository unitRepository,
            ProductRepository productRepository,
            UserRepository userRepository
    ) {
        this.inventoryRepository = inventoryRepository;
        this.unitRepository = unitRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public InventoryResponse create(CreateInventoryRequest request) {
        requireInventoryRole();

        if (inventoryRepository.existsByUnit_IdAndProduct_Id(request.unitId(), request.productId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Já existe registro de estoque para este produto nesta unidade."
            );
        }

        Unit unit = unitRepository.findById(request.unitId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unidade não encontrada."));

        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Produto não encontrado."));

        Inventory inventory = Inventory.builder()
                .unit(unit)
                .product(product)
                .quantity(request.quantity())
                .minimumQuantity(request.minimumQuantity())
                .build();

        return toResponse(inventoryRepository.save(inventory));
    }

    @Transactional(readOnly = true)
    public List<InventoryResponse> findAll(Long unitId) {
        requireInventoryRole();

        List<Inventory> items = (unitId != null)
                ? inventoryRepository.findByUnit_Id(unitId)
                : inventoryRepository.findAll();

        return items.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public InventoryResponse findById(Long id) {
        requireInventoryRole();
        return toResponse(getInventoryOrThrow(id));
    }

    @Transactional
    public InventoryResponse update(Long id, UpdateInventoryRequest request) {
        requireInventoryRole();
        Inventory inventory = getInventoryOrThrow(id);

        inventory.setQuantity(request.quantity());
        inventory.setMinimumQuantity(request.minimumQuantity());

        return toResponse(inventoryRepository.save(inventory));
    }

    @Transactional
    public InventoryResponse adjust(Long id, AdjustInventoryRequest request) {
        requireInventoryRole();
        Inventory inventory = getInventoryOrThrow(id);

        int updatedQuantity = inventory.getQuantity() + request.delta();
        if (updatedQuantity < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Saldo de estoque insuficiente para o ajuste informado."
            );
        }

        inventory.setQuantity(updatedQuantity);
        return toResponse(inventoryRepository.save(inventory));
    }

    @Transactional
    public String delete(Long id) {
        requireHeadquartersManager();
        Inventory inventory = getInventoryOrThrow(id);

        inventoryRepository.delete(inventory);
        inventoryRepository.flush();
        return "Registro de estoque removido com sucesso.";
    }

    private void requireInventoryRole() {
        UserRole role = getCurrentUser().getRoleName();
        if (role != UserRole.HEADQUARTERS_MANAGER && role != UserRole.STORE_MANAGER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Apenas gestores da matriz ou gerentes de loja podem gerenciar o estoque."
            );
        }
    }

    private void requireHeadquartersManager() {
        if (getCurrentUser().getRoleName() != UserRole.HEADQUARTERS_MANAGER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Apenas gestores da matriz podem excluir registros de estoque."
            );
        }
    }

    private User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuário não autenticado.");
        }
        if (auth.getPrincipal() instanceof User principalUser && principalUser.getId() != null) {
            return userRepository.findById(principalUser.getId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuário autenticado não encontrado."));
        }
        if (auth.getName() != null) {
            return userRepository.findByEmailAddress(auth.getName())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuário autenticado não encontrado."));
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuário não autenticado.");
    }

    private Inventory getInventoryOrThrow(Long id) {
        return inventoryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Registro de estoque não encontrado."));
    }

    private InventoryResponse toResponse(Inventory inventory) {
        boolean lowStock = inventory.getQuantity() <= inventory.getMinimumQuantity();

        return new InventoryResponse(
                inventory.getId(),
                inventory.getUnit().getId(),
                inventory.getUnit().getCode(),
                inventory.getUnit().getName(),
                inventory.getProduct().getId(),
                inventory.getProduct().getSku(),
                inventory.getProduct().getName(),
                inventory.getQuantity(),
                inventory.getMinimumQuantity(),
                lowStock,
                inventory.getCreatedAt(),
                inventory.getUpdatedAt()
        );
    }
}