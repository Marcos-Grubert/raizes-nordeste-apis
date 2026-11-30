package com.raizesnordeste.unit.service;

import com.raizesnordeste.unit.dto.CreateUnitRequest;
import com.raizesnordeste.unit.dto.UnitResponse;
import com.raizesnordeste.unit.dto.UpdateUnitRequest;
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
public class UnitService {

    private final UnitRepository unitRepository;
    private final UserRepository userRepository;

    public UnitService(UnitRepository unitRepository, UserRepository userRepository) {
        this.unitRepository = unitRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public UnitResponse create(CreateUnitRequest request) {
        requireHeadquartersManager();

        String normalizedCode = request.code().trim().toUpperCase();
        if (unitRepository.existsByCodeIgnoreCase(normalizedCode)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe uma unidade com este código.");
        }

        Unit unit = Unit.builder()
                .code(normalizedCode)
                .name(request.name().trim())
                .city(request.city().trim())
                .state(request.state().trim().toUpperCase())
                .kitchenType(request.kitchenType())
                .active(request.active() == null || request.active())
                .seasonalNotes(request.seasonalNotes() != null ? request.seasonalNotes().trim() : null)
                .build();

        return toResponse(unitRepository.save(unit));
    }

    @Transactional(readOnly = true)
    public List<UnitResponse> findAll() {
        UserRole role = getCurrentUser().getRoleName();

        if (role == UserRole.HEADQUARTERS_MANAGER
                || role == UserRole.STORE_MANAGER
                || role == UserRole.ATTENDANT
                || role == UserRole.COOK) {
            return unitRepository.findAll()
                    .stream()
                    .map(this::toResponse)
                    .toList();
        }

        if (role == UserRole.CUSTOMER) {
            return unitRepository.findByActiveTrue()
                    .stream()
                    .map(this::toResponse)
                    .toList();
        }

        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Acesso negado.");
    }

    @Transactional(readOnly = true)
    public UnitResponse findById(Long id) {
        UserRole role = getCurrentUser().getRoleName();
        Unit unit = getUnitOrThrow(id);

        if (role == UserRole.CUSTOMER && !unit.isActive()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unidade não encontrada.");
        }

        return toResponse(unit);
    }

    @Transactional
    public UnitResponse update(Long id, UpdateUnitRequest request) {
        requireHeadquartersManager();
        Unit unit = getUnitOrThrow(id);

        String normalizedCode = request.code().trim().toUpperCase();
        if (unitRepository.existsByCodeIgnoreCaseAndIdNot(normalizedCode, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe outra unidade com este código.");
        }

        unit.setCode(normalizedCode);
        unit.setName(request.name().trim());
        unit.setCity(request.city().trim());
        unit.setState(request.state().trim().toUpperCase());
        unit.setKitchenType(request.kitchenType());
        unit.setActive(request.active());
        unit.setSeasonalNotes(request.seasonalNotes() != null ? request.seasonalNotes().trim() : null);

        return toResponse(unitRepository.save(unit));
    }

    @Transactional
    public String delete(Long id) {
        requireHeadquartersManager();
        Unit unit = getUnitOrThrow(id);

        unitRepository.delete(unit);
        unitRepository.flush();
        return "Unidade removida com sucesso.";
    }

    private void requireHeadquartersManager() {
        if (getCurrentUser().getRoleName() != UserRole.HEADQUARTERS_MANAGER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Apenas gestores da matriz podem gerenciar unidades."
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

    private Unit getUnitOrThrow(Long id) {
        return unitRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unidade não encontrada."));
    }

    private UnitResponse toResponse(Unit unit) {
        return new UnitResponse(
                unit.getId(),
                unit.getCode(),
                unit.getName(),
                unit.getCity(),
                unit.getState(),
                unit.getKitchenType(),
                unit.isActive(),
                unit.getSeasonalNotes(),
                unit.getCreatedAt(),
                unit.getUpdatedAt()
        );
    }
}