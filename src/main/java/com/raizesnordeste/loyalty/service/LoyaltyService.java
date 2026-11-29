package com.raizesnordeste.loyalty.service;

import com.raizesnordeste.loyalty.dto.ConsentUpdateRequest;
import com.raizesnordeste.loyalty.dto.EnrollLoyaltyRequest;
import com.raizesnordeste.loyalty.dto.LoyaltyAccountResponse;
import com.raizesnordeste.loyalty.dto.PointsAdjustmentRequest;
import com.raizesnordeste.loyalty.model.LoyaltyAccount;
import com.raizesnordeste.loyalty.repository.LoyaltyAccountRepository;
import com.raizesnordeste.user.model.User;
import com.raizesnordeste.user.model.UserRole;
import com.raizesnordeste.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
public class LoyaltyService {

    private final LoyaltyAccountRepository loyaltyAccountRepository;
    private final UserRepository userRepository;

    public LoyaltyService(
            LoyaltyAccountRepository loyaltyAccountRepository,
            UserRepository userRepository
    ) {
        this.loyaltyAccountRepository = loyaltyAccountRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public LoyaltyAccountResponse enroll(EnrollLoyaltyRequest request) {
        User currentUser = getCurrentUser();

        if (currentUser.getRoleName() != UserRole.HEADQUARTERS_MANAGER
                && !currentUser.getId().equals(request.userId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Você só pode ativar a fidelidade para a sua própria conta."
            );
        }

        if (loyaltyAccountRepository.existsByUser_Id(request.userId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Já existe conta de fidelidade cadastrada para este usuário."
            );
        }

        User targetUser = userRepository.findById(request.userId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado."));

        LoyaltyAccount account = LoyaltyAccount.builder()
                .user(targetUser)
                .pointsBalance(0)
                .discountPercentage(BigDecimal.ZERO)
                .lgpdConsent(true)
                .lgpdConsentAt(Instant.now())
                .anonymized(false)
                .build();

        return toResponse(loyaltyAccountRepository.save(account));
    }

    @Transactional(readOnly = true)
    public List<LoyaltyAccountResponse> findAll() {
        requireManager();
        return loyaltyAccountRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public LoyaltyAccountResponse findById(Long id) {
        User currentUser = getCurrentUser();
        LoyaltyAccount account = getAccountOrThrow(id);
        checkAccess(account, currentUser);
        return toResponse(account);
    }

    @Transactional(readOnly = true)
    public LoyaltyAccountResponse findByUserId(Long userId) {
        User currentUser = getCurrentUser();
        if (currentUser.getRoleName() != UserRole.HEADQUARTERS_MANAGER
                && !currentUser.getId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Acesso negado.");
        }
        LoyaltyAccount account = loyaltyAccountRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conta de fidelidade não encontrada."));
        return toResponse(account);
    }

    @Transactional
    public LoyaltyAccountResponse adjustPoints(Long id, PointsAdjustmentRequest request) {
        requireManager();
        LoyaltyAccount account = getAccountOrThrow(id);

        if (account.isAnonymized()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Conta anonimizada não pode receber movimentação de pontos."
            );
        }

        int updatedPoints = account.getPointsBalance() + request.pointsDelta();
        if (updatedPoints < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Saldo de pontos insuficiente para a operação."
            );
        }

        account.setPointsBalance(updatedPoints);
        account.setDiscountPercentage(calculateProgressiveDiscount(updatedPoints));
        return toResponse(loyaltyAccountRepository.save(account));
    }

    @Transactional
    public LoyaltyAccountResponse updateConsent(Long id, ConsentUpdateRequest request) {
        User currentUser = getCurrentUser();
        LoyaltyAccount account = getAccountOrThrow(id);
        checkAccess(account, currentUser);

        account.setLgpdConsent(request.lgpdConsent());
        if (request.lgpdConsent() && account.getLgpdConsentAt() == null) {
            account.setLgpdConsentAt(Instant.now());
        }

        return toResponse(loyaltyAccountRepository.save(account));
    }

    @Transactional
    public LoyaltyAccountResponse anonymize(Long id) {
        User currentUser = getCurrentUser();
        LoyaltyAccount account = getAccountOrThrow(id);
        checkAccess(account, currentUser);

        account.setAnonymized(true);
        account.setLgpdConsent(false);
        account.setPointsBalance(0);
        account.setDiscountPercentage(BigDecimal.ZERO);

        return toResponse(loyaltyAccountRepository.save(account));
    }

    @Transactional
    public String delete(Long id) {
        requireManager();
        LoyaltyAccount account = getAccountOrThrow(id);

        loyaltyAccountRepository.delete(account);
        loyaltyAccountRepository.flush();
        return "Conta de fidelidade removida com sucesso.";
    }

    private BigDecimal calculateProgressiveDiscount(int points) {
        if (points >= 1000) {
            return BigDecimal.valueOf(15.00);
        }
        if (points >= 500) {
            return BigDecimal.valueOf(10.00);
        }
        if (points >= 200) {
            return BigDecimal.valueOf(5.00);
        }
        return BigDecimal.ZERO;
    }

    private void checkAccess(LoyaltyAccount account, User currentUser) {
        if (currentUser.getRoleName() == UserRole.HEADQUARTERS_MANAGER) {
            return;
        }
        if (currentUser.getRoleName() == UserRole.CUSTOMER
                && account.getUser() != null
                && account.getUser().getId().equals(currentUser.getId())) {
            return;
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Você não tem permissão para acessar esta conta de fidelidade.");
    }

    private void requireManager() {
        User currentUser = getCurrentUser();
        if (currentUser.getRoleName() != UserRole.HEADQUARTERS_MANAGER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Apenas gestores da matriz podem executar esta operação."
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

    private LoyaltyAccount getAccountOrThrow(Long id) {
        return loyaltyAccountRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conta de fidelidade não encontrada."));
    }

    private LoyaltyAccountResponse toResponse(LoyaltyAccount account) {
        String identifier = account.isAnonymized()
                ? "ANONIMIZADO-" + account.getId()
                : account.getUser().getEmailAddress();

        return new LoyaltyAccountResponse(
                account.getId(),
                account.getUser().getId(),
                identifier,
                account.getPointsBalance(),
                account.getDiscountPercentage(),
                account.isLgpdConsent(),
                account.getLgpdConsentAt(),
                account.isAnonymized(),
                account.getCreatedAt(),
                account.getUpdatedAt()
        );
    }
}