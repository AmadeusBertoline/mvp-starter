package com.brex.mvp_starter.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.brex.mvp_starter.client.ViaCepClient;
import com.brex.mvp_starter.dto.ViaCepResponse;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/cep")
@RequiredArgsConstructor
public class CepController {

    private final ViaCepClient viaCepClient;

    @GetMapping("/{cep}")
    public ViaCepResponse consultar(@PathVariable String cep) {
        return viaCepClient.consultaCep(cep);
    }

}
