package com.raizesnordeste.product.service;

import com.raizesnordeste.product.dto.CreateProductRequest;
import com.raizesnordeste.product.dto.ProductResponse;
import com.raizesnordeste.product.dto.UpdateProductRequest;
import com.raizesnordeste.product.model.Product;
import com.raizesnordeste.product.model.SeasonalTag;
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
public class ProductService {

    private final ProductRepository productRepository;
    private final UnitRepository unitRepository;
    private final UserRepository userRepository;

    public ProductService(
            ProductRepository productRepository,
            UnitRepository unitRepository,
            UserRepository userRepository
    ) {
        this.productRepository = productRepository;
        this.unitRepository = unitRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ProductResponse create(CreateProductRequest request) {
        requireProductCreator();

        String normalizedSku = request.sku().trim().toUpperCase();
        if (productRepository.existsBySkuIgnoreCase(normalizedSku)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe um produto com este SKU.");
        }

        Unit unit = resolveUnit(request.unitId());

        Product product = Product.builder()
                .sku(normalizedSku)
                .name(request.name().trim())
                .description(request.description() != null ? request.description().trim() : null)
                .price(request.price())
                .category(request.category())
                .seasonalTag(request.seasonalTag() != null ? request.seasonalTag() : SeasonalTag.NONE)
                .available(request.available() == null || request.available())
                .unit(unit)
                .build();

        return toResponse(productRepository.save(product));
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> findAll(Long unitId) {
        UserRole role = getCurrentUser().getRoleName();

        if (role == UserRole.HEADQUARTERS_MANAGER
                || role == UserRole.STORE_MANAGER
                || role == UserRole.ATTENDANT
                || role == UserRole.COOK) {
            List<Product> products = (unitId != null)
                    ? productRepository.findByUnit_Id(unitId)
                    : productRepository.findAll();
            return products.stream().map(this::toResponse).toList();
        }

        if (role == UserRole.CUSTOMER) {
            List<Product> products = (unitId != null)
                    ? productRepository.findByUnit_IdAndAvailableTrue(unitId)
                    : productRepository.findByAvailableTrue();
            return products.stream().map(this::toResponse).toList();
        }

        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Acesso negado.");
    }

    @Transactional(readOnly = true)
    public ProductResponse findById(Long id) {
        UserRole role = getCurrentUser().getRoleName();
        Product product = getProductOrThrow(id);

        if (role == UserRole.CUSTOMER && !product.isAvailable()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Produto não encontrado.");
        }

        return toResponse(product);
    }

    @Transactional
    public ProductResponse update(Long id, UpdateProductRequest request) {
        requireHeadquartersManager();
        Product product = getProductOrThrow(id);

        String normalizedSku = request.sku().trim().toUpperCase();
        if (productRepository.existsBySkuIgnoreCaseAndIdNot(normalizedSku, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe outro produto com este SKU.");
        }

        Unit unit = resolveUnit(request.unitId());

        product.setSku(normalizedSku);
        product.setName(request.name().trim());
        product.setDescription(request.description() != null ? request.description().trim() : null);
        product.setPrice(request.price());
        product.setCategory(request.category());
        product.setSeasonalTag(request.seasonalTag());
        product.setAvailable(request.available());
        product.setUnit(unit);

        return toResponse(productRepository.save(product));
    }

    @Transactional
    public String delete(Long id) {
        requireHeadquartersManager();
        Product product = getProductOrThrow(id);

        productRepository.delete(product);
        productRepository.flush();
        return "Produto removido com sucesso.";
    }

    private Unit resolveUnit(Long unitId) {
        if (unitId == null) {
            return null;
        }
        return unitRepository.findById(unitId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unidade informada não encontrada."));
    }

    private void requireProductCreator() {
        UserRole role = getCurrentUser().getRoleName();
        if (role != UserRole.HEADQUARTERS_MANAGER && role != UserRole.COOK) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Apenas gestores da matriz ou cozinha podem cadastrar produtos."
            );
        }
    }

    private void requireHeadquartersManager() {
        if (getCurrentUser().getRoleName() != UserRole.HEADQUARTERS_MANAGER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Apenas gestores da matriz podem gerenciar produtos."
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

    private Product getProductOrThrow(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Produto não encontrado."));
    }

    private ProductResponse toResponse(Product product) {
        Long unitId = product.getUnit() != null ? product.getUnit().getId() : null;
        String unitCode = product.getUnit() != null ? product.getUnit().getCode() : null;

        return new ProductResponse(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getCategory(),
                product.getSeasonalTag(),
                product.isAvailable(),
                unitId,
                unitCode,
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }
}