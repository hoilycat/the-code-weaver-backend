package com.weaver.backend;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "supabase.url=http://localhost",
        "supabase.key=test-key",
        "supabase.bucket=test-bucket",
        "admin.password=test-password",
        "spring.datasource.url=jdbc:h2:mem:authtest",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class AdminAuthTests {

    private static final String ORIGIN = "https://the-weaver.vercel.app";

    @Autowired
    private MockMvc mvc;

    @Test
    void readingStaysPublic() throws Exception {
        mvc.perform(get("/api/projects")).andExpect(status().isOk());
        mvc.perform(get("/api/projects/wake-up")).andExpect(status().isOk());
        mvc.perform(head("/api/projects/wake-up")).andExpect(status().isOk());
    }

    @Test
    void writingWithoutLoginIsRejected() throws Exception {
        String body = "{\"title\":\"x\"}";
        mvc.perform(post("/api/projects").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
        mvc.perform(put("/api/projects/1").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/projects/1")).andExpect(status().isUnauthorized());
        mvc.perform(multipart("/api/projects/upload-multiple").file("files", new byte[]{1}))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/projects/1").header("Authorization", "Bearer secret-key-12345"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectedRequestStillCarriesCorsHeader() throws Exception {
        mvc.perform(delete("/api/projects/1").header("Origin", ORIGIN))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("Access-Control-Allow-Origin", ORIGIN));
        mvc.perform(options("/api/projects/1").header("Origin", ORIGIN)
                        .header("Access-Control-Request-Method", "PUT")
                        .header("Access-Control-Request-Headers", "authorization,content-type"))
                .andExpect(status().isOk());
    }

    @Test
    void loginTokenAllowsWriting() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"password\":\"wrong\"}")).andExpect(status().isUnauthorized());

        String json = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"test-password\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String token = json.replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");

        mvc.perform(post("/api/projects").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"x\"}"))
                .andExpect(status().isOk());
    }
}
