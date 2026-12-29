package com.sophiaakemi.banco.integracao;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class InterfaceWebIT extends TesteDeIntegracao {

    @Test
    @DisplayName("as telas da interface abrem sem login, mas os dados continuam protegidos")
    void interfacePublicaDadosProtegidos() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk());
        mvc.perform(get("/index.html")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Banco Digital")));
        mvc.perform(get("/app/app.js")).andExpect(status().isOk());
        mvc.perform(get("/contas")).andExpect(status().isUnauthorized());
    }
}
