package io.github.logeshlodi.apiframework.payments.service;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.logeshlodi.apiframework.payments.domain.Payment;
import io.github.logeshlodi.apiframework.payments.domain.PaymentRepository;
import io.github.logeshlodi.apiframework.payments.domain.PaymentStatus;
import io.github.logeshlodi.apiframework.payments.events.PaymentEventPublisher;

/**
 * Business rules, kept deliberately small and testable:
 * <ul>
 *   <li>the same Idempotency-Key returns the original payment instead of charging twice;</li>
 *   <li>card numbers must pass the Luhn check, currencies must be supported (else 422);</li>
 *   <li>amounts above 1,00,000.00 are declined with ISO 8583 response code 51 (insufficient funds);</li>
 *   <li>every new payment is published as an event (Kafka when enabled).</li>
 * </ul>
 */
@Service
public class PaymentService {

    static final long DECLINE_ABOVE_MINOR = 10_000_000L; // 1,00,000.00 in minor units
    private static final Set<String> SUPPORTED_CURRENCIES = Set.of("INR", "USD", "EUR", "GBP");

    private final PaymentRepository repository;
    private final PaymentEventPublisher events;
    private final Clock clock;

    public PaymentService(PaymentRepository repository, PaymentEventPublisher events, Optional<Clock> clock) {
        this.repository = repository;
        this.events = events;
        this.clock = clock.orElse(Clock.systemUTC());
    }

    @Transactional
    public PaymentResult create(String idempotencyKey, PaymentCommand request) {
        Optional<Payment> existing = repository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            return new PaymentResult(existing.get(), true);
        }
        if (!SUPPORTED_CURRENCIES.contains(request.currency())) {
            throw new PaymentRejectedException("UNSUPPORTED_CURRENCY", "Currency " + request.currency() + " is not supported");
        }
        if (!passesLuhn(request.cardNumber())) {
            throw new PaymentRejectedException("INVALID_CARD", "Card number fails the Luhn check");
        }
        boolean declined = request.amountMinor() > DECLINE_ABOVE_MINOR;
        Payment payment = repository.save(new Payment(
                "pay_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16),
                idempotencyKey,
                request.merchantId(),
                request.amountMinor(),
                request.currency(),
                mask(request.cardNumber()),
                declined ? PaymentStatus.DECLINED : PaymentStatus.AUTHORISED,
                declined ? "51" : "00",
                Instant.now(clock)));
        events.paymentCreated(payment);
        return new PaymentResult(payment, false);
    }

    @Transactional(readOnly = true)
    public Optional<Payment> find(String id) {
        return repository.findById(id);
    }

    @Transactional(readOnly = true)
    public Page<Payment> findByMerchant(String merchantId, Pageable pageable) {
        return repository.findByMerchantId(merchantId, pageable);
    }

    /** First 6 and last 4 digits visible, the PCI DSS maximum. */
    static String mask(String pan) {
        return pan.substring(0, 6) + "*".repeat(pan.length() - 10) + pan.substring(pan.length() - 4);
    }

    /** The Luhn (mod 10) checksum every card number carries in its last digit. */
    static boolean passesLuhn(String digits) {
        int sum = 0;
        boolean doubleIt = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int digit = digits.charAt(i) - '0';
            if (doubleIt) {
                digit *= 2;
                if (digit > 9) {
                    digit -= 9;
                }
            }
            sum += digit;
            doubleIt = !doubleIt;
        }
        return sum % 10 == 0;
    }
}
