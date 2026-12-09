package mx.edu.utez.lana;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Prueba de punta a punta (con H2) de login, tokens y permisos por rol. */
@SpringBootTest
@AutoConfigureMockMvc
class SeguridadIntegracionTest {

    @Autowired MockMvc mvc;

    private String token(String email, String password) throws Exception {
        MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk()).andReturn();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"token\":\"([^\"]+)\"").matcher(r.getResponse().getContentAsString());
        m.find();
        return "Bearer " + m.group(1);
    }

    @Test
    void sinTokenSeRespondeUnauthorized() throws Exception {
        mvc.perform(get("/api/resumen")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/categorias")).andExpect(status().isUnauthorized());
    }

    @Test
    void tokenFalsoSeRechaza() throws Exception {
        mvc.perform(get("/api/resumen").header("Authorization", "Bearer abc.def.ghi"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginConClaveIncorrectaFalla() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@lana.com\",\"password\":\"incorrecta\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registroValidaLosDatosDeEntrada() throws Exception {
        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Ana\",\"email\":\"no-es-correo\",\"password\":\"corta\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void usuarioNormalNoPuedeAdministrarCatalogosNiUsuarios() throws Exception {
        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"Ana\",\"email\":\"ana@lana.com\",\"password\":\"clave12345\"}"))
                .andExpect(status().isCreated());
        String t = token("ana@lana.com", "clave12345");

        mvc.perform(get("/api/resumen").header("Authorization", t)).andExpect(status().isOk());
        mvc.perform(get("/api/categorias").header("Authorization", t)).andExpect(status().isOk());
        mvc.perform(post("/api/categorias").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"Mascotas\",\"tipo\":\"GASTO\",\"color\":\"#112233\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/usuarios").header("Authorization", t)).andExpect(status().isForbidden());
    }

    @Test
    void superAdminAdministraCatalogosPeroNoUsaFinanzas() throws Exception {
        String t = token("admin@lana.com", "Admin12345");

        mvc.perform(post("/api/categorias").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"Mascotas\",\"tipo\":\"GASTO\",\"color\":\"#112233\"}"))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/categorias").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"Mala\",\"tipo\":\"GASTO\",\"color\":\"rojo\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/admin/usuarios").header("Authorization", t)).andExpect(status().isOk());
        mvc.perform(get("/api/resumen").header("Authorization", t)).andExpect(status().isForbidden());
    }
}