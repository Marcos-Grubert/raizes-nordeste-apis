package com.raizesnordeste.address.service;

import com.raizesnordeste.address.dto.AddressResponse;
import com.raizesnordeste.address.dto.CreateAddressRequest;
import com.raizesnordeste.address.dto.UpdateAddressRequest;
import com.raizesnordeste.address.model.Address;
import com.raizesnordeste.address.repository.AddressRepository;
import com.raizesnordeste.customer.model.Customer;
import com.raizesnordeste.customer.repository.CustomerRepository;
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
import java.util.Optional;

@Service
public class AddressService {

    private final AddressRepository addressRepository;
    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;

    public AddressService(
            AddressRepository addressRepository,
            CustomerRepository customerRepository,
            UserRepository userRepository
    ) {
        this.addressRepository = addressRepository;
        this.customerRepository = customerRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public AddressResponse create(CreateAddressRequest request) {
        User currentUser = getCurrentUser();
        Long targetCustomerId = resolveCustomerIdForCreate(currentUser, request.customerId());

        Customer customer = customerRepository.findById(targetCustomerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente não encontrado."));

        checkOwnershipOrManager(currentUser, customer.getId());

        boolean isDefault = request.defaultAddress() == null || request.defaultAddress();
        if (isDefault) {
            clearDefaultAddress(customer.getId(), null);
        }

        Address address = Address.builder()
                .customerId(customer.getId())
                .zipCode(request.zipCode().trim())
                .street(request.street().trim())
                .number(request.number().trim())
                .complement(request.complement() != null ? request.complement().trim() : null)
                .neighborhood(request.neighborhood().trim())
                .city(request.city().trim())
                .state(request.state().trim().toUpperCase())
                .defaultAddress(isDefault)
                .build();

        return toResponse(addressRepository.save(address));
    }

    @Transactional(readOnly = true)
    public List<AddressResponse> findAll() {
        User currentUser = getCurrentUser();

        if (currentUser.getRoleName() == UserRole.HEADQUARTERS_MANAGER) {
            return addressRepository.findAll()
                    .stream()
                    .map(this::toResponse)
                    .toList();
        }

        if (currentUser.getRoleName() == UserRole.CUSTOMER) {
            return resolveOwnCustomer(currentUser)
                    .map(customer -> addressRepository.findByCustomerId(customer.getId())
                            .stream()
                            .map(this::toResponse)
                            .toList())
                    .orElse(List.of());
        }

        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Acesso negado.");
    }

    @Transactional(readOnly = true)
    public AddressResponse findById(Long id) {
        Address address = getAddressOrThrow(id);
        User currentUser = getCurrentUser();
        checkOwnershipOrManager(currentUser, address.getCustomerId());
        return toResponse(address);
    }

    @Transactional
    public AddressResponse update(Long id, UpdateAddressRequest request) {
        Address address = getAddressOrThrow(id);
        User currentUser = getCurrentUser();
        checkOwnershipOrManager(currentUser, address.getCustomerId());

        if (Boolean.TRUE.equals(request.defaultAddress())) {
            clearDefaultAddress(address.getCustomerId(), address.getId());
        }

        address.setZipCode(request.zipCode().trim());
        address.setStreet(request.street().trim());
        address.setNumber(request.number().trim());
        address.setComplement(request.complement() != null ? request.complement().trim() : null);
        address.setNeighborhood(request.neighborhood().trim());
        address.setCity(request.city().trim());
        address.setState(request.state().trim().toUpperCase());
        address.setDefaultAddress(Boolean.TRUE.equals(request.defaultAddress()));

        return toResponse(addressRepository.save(address));
    }

    @Transactional
    public String delete(Long id) {
        Address address = getAddressOrThrow(id);
        User currentUser = getCurrentUser();
        checkOwnershipOrManager(currentUser, address.getCustomerId());

        addressRepository.delete(address);
        addressRepository.flush();
        return "Endereço removido com sucesso.";
    }

    private Long resolveCustomerIdForCreate(User currentUser, Long requestedCustomerId) {
        if (currentUser.getRoleName() == UserRole.HEADQUARTERS_MANAGER) {
            if (requestedCustomerId == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe o customerId do cliente.");
            }
            return requestedCustomerId;
        }

        if (currentUser.getRoleName() == UserRole.CUSTOMER) {
            Long ownCustomerId = resolveOwnCustomer(currentUser)
                    .map(Customer::getId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Cliente vinculado não encontrado."));
            if (requestedCustomerId != null && !requestedCustomerId.equals(ownCustomerId)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Acesso negado para este cliente.");
            }
            return ownCustomerId;
        }

        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Acesso negado.");
    }

    private void clearDefaultAddress(Long customerId, Long excludeAddressId) {
        List<Address> addresses = addressRepository.findByCustomerId(customerId);
        for (Address item : addresses) {
            if (item.isDefaultAddress() && (excludeAddressId == null || !item.getId().equals(excludeAddressId))) {
                item.setDefaultAddress(false);
                addressRepository.save(item);
            }
        }
    }

    private void checkOwnershipOrManager(User currentUser, Long targetCustomerId) {
        if (currentUser.getRoleName() == UserRole.HEADQUARTERS_MANAGER) {
            return;
        }
        if (currentUser.getRoleName() == UserRole.CUSTOMER) {
            Long ownCustomerId = resolveOwnCustomer(currentUser)
                    .map(Customer::getId)
                    .orElse(null);
            if (ownCustomerId != null && ownCustomerId.equals(targetCustomerId)) {
                return;
            }
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Acesso negado para este endereço.");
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

    private Address getAddressOrThrow(Long id) {
        return addressRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Endereço não encontrado."));
    }

    private AddressResponse toResponse(Address address) {
        return new AddressResponse(
                address.getId(),
                address.getCustomerId(),
                address.getZipCode(),
                address.getStreet(),
                address.getNumber(),
                address.getComplement(),
                address.getNeighborhood(),
                address.getCity(),
                address.getState(),
                address.isDefaultAddress(),
                address.getCreatedAt(),
                address.getUpdatedAt()
        );
    }
}