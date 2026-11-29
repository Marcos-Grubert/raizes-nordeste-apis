package com.raizesnordeste.customer.service;

import com.raizesnordeste.customer.dto.CreateCustomerRequest;
import com.raizesnordeste.customer.dto.CustomerResponse;
import com.raizesnordeste.customer.dto.UpdateCustomerRequest;
import com.raizesnordeste.customer.model.Customer;
import com.raizesnordeste.customer.repository.CustomerRepository;
import com.raizesnordeste.user.model.User;
import com.raizesnordeste.user.model.UserRole;
import com.raizesnordeste.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public CustomerService(
            CustomerRepository customerRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.customerRepository = customerRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public CustomerResponse create(CreateCustomerRequest request) {
        String normalizedEmail = request.emailAddress().trim().toLowerCase();
        if (customerRepository.existsByEmailAddress(normalizedEmail)
                || userRepository.findByEmailAddress(normalizedEmail).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe um cadastro com este e-mail.");
        }

        Customer customer = Customer.builder()
                .fullName(request.fullName().trim())
                .emailAddress(normalizedEmail)
                .phoneNumber(request.phoneNumber())
                .active(true)
                .build();
        Customer savedCustomer = customerRepository.save(customer);

        User customerUser = User.builder()
                .customerId(savedCustomer.getId())
                .fullName(request.fullName().trim())
                .emailAddress(normalizedEmail)
                .passwordHash(passwordEncoder.encode(request.rawPassword()))
                .roleName(UserRole.CUSTOMER)
                .activeAccount(true)
                .emailConfirmed(false)
                .build();
        userRepository.save(customerUser);

        return toResponse(savedCustomer);
    }

    @Transactional(readOnly = true)
    public List<CustomerResponse> findAll() {
        User currentUser = getCurrentUser();
        if (currentUser.getRoleName() == UserRole.HEADQUARTERS_MANAGER) {
            return customerRepository.findAll()
                    .stream()
                    .map(this::toResponse)
                    .toList();
        }

        if (currentUser.getRoleName() == UserRole.CUSTOMER) {
            return resolveOwnCustomer(currentUser)
                    .map(customer -> List.of(toResponse(customer)))
                    .orElse(List.of());
        }

        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Acesso negado.");
    }

    @Transactional(readOnly = true)
    public CustomerResponse findById(Long id) {
        Customer customer = getCustomerOrThrow(id);
        User currentUser = getCurrentUser();

        if (currentUser.getRoleName() == UserRole.HEADQUARTERS_MANAGER) {
            return toResponse(customer);
        }

        if (currentUser.getRoleName() == UserRole.CUSTOMER) {
            Customer ownCustomer = resolveOwnCustomer(currentUser)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Acesso negado para este cliente."));
            if (!ownCustomer.getId().equals(customer.getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Acesso negado para este cliente.");
            }
            return toResponse(customer);
        }

        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Acesso negado.");
    }

    @Transactional
    public CustomerResponse update(Long id, UpdateCustomerRequest request) {
        Customer customer = getCustomerOrThrow(id);
        User currentUser = checkOwnershipOrManager(customer.getId());

        String normalizedEmail = request.emailAddress().trim().toLowerCase();
        String previousEmail = customer.getEmailAddress();

        if (!previousEmail.equalsIgnoreCase(normalizedEmail)) {
            if (customerRepository.existsByEmailAddress(normalizedEmail)
                    || userRepository.findByEmailAddress(normalizedEmail).isPresent()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe um cadastro com este e-mail.");
            }
        }

        String normalizedName = request.fullName().trim();
        customer.setFullName(normalizedName);
        customer.setEmailAddress(normalizedEmail);
        customer.setPhoneNumber(request.phoneNumber());
        customer.setActive(request.active());

        Customer savedCustomer = customerRepository.save(customer);

        syncLinkedUser(savedCustomer, previousEmail, currentUser);

        return toResponse(savedCustomer);
    }

    @Transactional(rollbackFor = Exception.class)
    public String delete(Long id) {
        Customer customer = getCustomerOrThrow(id);
        checkOwnershipOrManager(customer.getId());

        try {
            userRepository.findAll().stream()
                    .filter(user -> customer.getId().equals(user.getCustomerId())
                            || (customer.getEmailAddress() != null
                            && customer.getEmailAddress().equalsIgnoreCase(user.getEmailAddress())))
                    .forEach(userRepository::delete);

            customerRepository.delete(customer);

            userRepository.flush();
            customerRepository.flush();

            return "Cliente e usuário removidos com sucesso.";
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Não foi possível deletar o cliente e o usuário vinculado."
            );
        }
    }

    private void syncLinkedUser(Customer customer, String previousEmail, User currentUser) {
        Optional<User> linkedUserOpt = (currentUser.getCustomerId() != null && currentUser.getCustomerId().equals(customer.getId()))
                ? Optional.of(currentUser)
                : userRepository.findByEmailAddress(previousEmail);

        linkedUserOpt.ifPresent(linkedUser -> {
            linkedUser.setFullName(customer.getFullName());
            if (!linkedUser.isEmailConfirmed()) {
                linkedUser.setEmailAddress(customer.getEmailAddress());
            }
            linkedUser.setActiveAccount(customer.isActive());
            userRepository.save(linkedUser);
        });
    }

    private User checkOwnershipOrManager(Long targetCustomerId) {
        User currentUser = getCurrentUser();
        if (currentUser.getRoleName() == UserRole.HEADQUARTERS_MANAGER) {
            return currentUser;
        }
        if (currentUser.getRoleName() == UserRole.CUSTOMER) {
            Long ownCustomerId = resolveOwnCustomer(currentUser)
                    .map(Customer::getId)
                    .orElse(null);
            if (ownCustomerId != null && ownCustomerId.equals(targetCustomerId)) {
                return currentUser;
            }
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Acesso negado para este cliente.");
    }

    private Optional<Customer> resolveOwnCustomer(User currentUser) {
        if (currentUser.getCustomerId() != null) {
            return customerRepository.findById(currentUser.getCustomerId());
        }
        if (currentUser.getEmailAddress() != null) {
            return customerRepository.findByEmailAddress(currentUser.getEmailAddress());
        }
        return Optional.empty();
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

    private Customer getCustomerOrThrow(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente não encontrado."));
    }

    private CustomerResponse toResponse(Customer customer) {
        return new CustomerResponse(
                customer.getId(),
                customer.getFullName(),
                customer.getEmailAddress(),
                customer.getPhoneNumber(),
                customer.isActive(),
                customer.getCreatedAt(),
                customer.getUpdatedAt()
        );
    }
}