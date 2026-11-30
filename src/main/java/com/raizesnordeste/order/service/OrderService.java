package com.raizesnordeste.order.service;

import com.raizesnordeste.order.dto.*;
import com.raizesnordeste.order.model.*;
import com.raizesnordeste.order.repository.OrderRepository;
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

import java.math.BigDecimal;
import java.util.List;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UnitRepository unitRepository;
    private final UserRepository userRepository;

    public OrderService(
            OrderRepository orderRepository,
            ProductRepository productRepository,
            UnitRepository unitRepository,
            UserRepository userRepository
    ) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.unitRepository = unitRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public OrderResponse create(CreateOrderRequest request) {
        User currentUser = getCurrentUser();

        Unit unit = unitRepository.findById(request.unitId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unidade não encontrada."));

        if (!unit.isActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unidade está inativa para novos pedidos.");
        }

        Order order = Order.builder()
                .customerUser(currentUser)
                .unit(unit)
                .channel(request.channel())
                .status(OrderStatus.PENDING_PAYMENT)
                .paymentStatus(PaymentStatus.PENDING)
                .totalAmount(BigDecimal.ZERO)
                .notes(request.notes() != null ? request.notes().trim() : null)
                .build();

        BigDecimal total = BigDecimal.ZERO;

        for (OrderItemRequest itemReq : request.items()) {
            Product product = productRepository.findById(itemReq.productId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Produto não encontrado: " + itemReq.productId()
                    ));

            if (!product.isAvailable()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Produto indisponível no momento: " + product.getName()
                );
            }

            if (product.getUnit() != null && !product.getUnit().getId().equals(unit.getId())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Produto " + product.getName() + " não pertence à unidade selecionada."
                );
            }

            BigDecimal unitPrice = product.getPrice();
            BigDecimal subtotal = unitPrice.multiply(BigDecimal.valueOf(itemReq.quantity()));
            total = total.add(subtotal);

            OrderItem orderItem = OrderItem.builder()
                    .product(product)
                    .quantity(itemReq.quantity())
                    .unitPrice(unitPrice)
                    .subtotal(subtotal)
                    .build();

            order.addItem(orderItem);
        }

        order.setTotalAmount(total);
        return toResponse(orderRepository.save(order));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> findAll() {
        User currentUser = getCurrentUser();
        UserRole role = currentUser.getRoleName();

        if (role == UserRole.HEADQUARTERS_MANAGER
                || role == UserRole.STORE_MANAGER
                || role == UserRole.ATTENDANT
                || role == UserRole.COOK) {
            return orderRepository.findAllByOrderByCreatedAtDesc()
                    .stream()
                    .map(this::toResponse)
                    .toList();
        }

        if (role == UserRole.CUSTOMER) {
            return orderRepository.findByCustomerUser_IdOrderByCreatedAtDesc(currentUser.getId())
                    .stream()
                    .map(this::toResponse)
                    .toList();
        }

        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Acesso negado.");
    }

    @Transactional(readOnly = true)
    public OrderResponse findById(Long id) {
        User currentUser = getCurrentUser();
        Order order = getOrderOrThrow(id);
        checkOrderAccess(order, currentUser);
        return toResponse(order);
    }

    @Transactional
    public OrderResponse updateStatus(Long id, UpdateOrderStatusRequest request) {
        UserRole role = getCurrentUser().getRoleName();
        if (role != UserRole.HEADQUARTERS_MANAGER
                && role != UserRole.STORE_MANAGER
                && role != UserRole.ATTENDANT
                && role != UserRole.COOK) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Apenas equipe operacional ou gestão pode atualizar o status do pedido."
            );
        }

        Order order = getOrderOrThrow(id);
        order.setStatus(request.status());
        return toResponse(orderRepository.save(order));
    }

    @Transactional
    public OrderResponse registerPaymentResult(Long id, PaymentCallbackRequest request) {
        UserRole role = getCurrentUser().getRoleName();
        if (role != UserRole.HEADQUARTERS_MANAGER && role != UserRole.STORE_MANAGER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Apenas gestão pode registrar o retorno de pagamento do pedido."
            );
        }

        Order order = getOrderOrThrow(id);
        order.setPaymentStatus(request.paymentStatus());
        if (request.paymentReference() != null && !request.paymentReference().isBlank()) {
            order.setPaymentReference(request.paymentReference().trim());
        }

        if (request.paymentStatus() == PaymentStatus.APPROVED) {
            if (order.getStatus() == OrderStatus.CREATED || order.getStatus() == OrderStatus.PENDING_PAYMENT) {
                order.setStatus(OrderStatus.PAID);
            }
        } else if (request.paymentStatus() == PaymentStatus.DECLINED || request.paymentStatus() == PaymentStatus.ERROR) {
            if (order.getStatus() != OrderStatus.CANCELLED) {
                order.setStatus(OrderStatus.PAYMENT_FAILED);
            }
        }

        return toResponse(orderRepository.save(order));
    }

    @Transactional
    public OrderResponse cancel(Long id) {
        User currentUser = getCurrentUser();
        Order order = getOrderOrThrow(id);
        checkOrderAccess(order, currentUser);

        if (order.getStatus() == OrderStatus.COMPLETED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pedido já concluído não pode ser cancelado.");
        }

        order.setStatus(OrderStatus.CANCELLED);
        return toResponse(orderRepository.save(order));
    }

    @Transactional
    public String delete(Long id) {
        if (getCurrentUser().getRoleName() != UserRole.HEADQUARTERS_MANAGER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Apenas gestores da matriz podem excluir pedidos."
            );
        }

        Order order = getOrderOrThrow(id);
        orderRepository.delete(order);
        orderRepository.flush();
        return "Pedido removido com sucesso.";
    }

    private void checkOrderAccess(Order order, User currentUser) {
        UserRole role = currentUser.getRoleName();
        if (role == UserRole.HEADQUARTERS_MANAGER
                || role == UserRole.STORE_MANAGER
                || role == UserRole.ATTENDANT
                || role == UserRole.COOK) {
            return;
        }
        if (role == UserRole.CUSTOMER
                && order.getCustomerUser() != null
                && order.getCustomerUser().getId().equals(currentUser.getId())) {
            return;
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Você não tem permissão para acessar este pedido.");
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

    private Order getOrderOrThrow(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido não encontrado."));
    }

    private OrderResponse toResponse(Order order) {
        List<OrderItemResponse> itemResponses = order.getItems().stream()
                .map(item -> new OrderItemResponse(
                        item.getId(),
                        item.getProduct().getId(),
                        item.getProduct().getSku(),
                        item.getProduct().getName(),
                        item.getQuantity(),
                        item.getUnitPrice(),
                        item.getSubtotal()
                ))
                .toList();

        return new OrderResponse(
                order.getId(),
                order.getCustomerUser().getId(),
                order.getCustomerUser().getEmailAddress(),
                order.getUnit().getId(),
                order.getUnit().getCode(),
                order.getChannel(),
                order.getStatus(),
                order.getPaymentStatus(),
                order.getPaymentReference(),
                order.getTotalAmount(),
                order.getNotes(),
                itemResponses,
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }
}