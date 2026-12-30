package org.example.assets.application.ports.out;

import reactor.core.publisher.Mono;

public interface PasswordOut {

    Mono<String> encode(CharSequence rawPassword);

    Mono<Boolean> matches(CharSequence rawPassword, String encodedPassword);
}

