package io.github.logeshlodi.apiframework.payments;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * A small card-payments service that exists only to be tested (Phase C of the
 * learning roadmap). The tests start it themselves, in-process, on a random port;
 * to run it by hand use {@code java -cp ... io.github.logeshlodi.apiframework.payments.PaymentsApplication} or an IDE.
 */
@SpringBootApplication
public class PaymentsApplication {

    public static void main(String[] args) {
        SpringApplication.run(PaymentsApplication.class, args);
    }
}
