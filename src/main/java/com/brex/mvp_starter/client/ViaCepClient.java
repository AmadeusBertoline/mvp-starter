package com.brex.mvp_starter.client;

import java.time.Duration;

import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.brex.mvp_starter.dto.ViaCepResponse;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class ViaCepClient {

    private final RestClient restClient;

    public ViaCepClient(RestClient.Builder builder) {

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(5));

        restClient = builder
                .baseUrl("https://viacep.com.br/ws")
                .requestFactory(factory)
                .build();

    }

    public ViaCepResponse consultaCep(String cep) {

        try {
            ViaCepResponse response = restClient.get()
                    .uri("/{cep}/json/", cep)
                    .retrieve()
                    .body(ViaCepResponse.class);

            if (response == null || Boolean.TRUE.equals(response.erro())) {
                throw new IllegalArgumentException("CEP não encontrado: " + cep);
            }

            return response;

        } catch (RestClientException ex) {
            log.error("Erro ao consultar ViaCEP para o CEP {}", cep, ex);
            throw new RuntimeException("Falha ao consultar serviço externo de CEP.", ex);
        }

    }

}
