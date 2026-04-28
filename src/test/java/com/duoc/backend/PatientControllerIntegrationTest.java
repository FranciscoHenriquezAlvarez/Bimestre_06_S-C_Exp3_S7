package com.duoc.backend;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.http.*;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.test.web.servlet.MockMvc;

import com.duoc.backend.patient.Patient;
import com.duoc.backend.patient.PatientRepository;
import com.duoc.backend.user.User;
import com.duoc.backend.user.UserRepository;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import static org.junit.jupiter.api.Assertions.*;

@ActiveProfiles("test") // Activa el perfil de pruebas
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc // Configura MockMvc automáticamente
class PatientControllerIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private Environment environment;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PatientRepository patientRepository;

    private String getBaseUrl() {
        return "http://localhost:" + port;
    }

    @BeforeEach
    void setUp() {
        patientRepository.deleteAll();
        userRepository.deleteAll();

        User testUser = new User();
        testUser.setUsername("prueba");
        testUser.setPassword("123456");
        testUser.setEmail("prueba@test.com");
        testUser.setEnabled(true);
        userRepository.save(testUser);

        Patient patient = new Patient();
        patient.setName("Firulais");
        patient.setSpecies("Perro");
        patient.setBreed("Mestizo");
        patient.setAge(3);
        patient.setOwner("Juan Perez");
        patientRepository.save(patient);
    }

    private String getBearerToken() {
        String loginUrl = getBaseUrl() + "/login";
        HttpHeaders loginHeaders = new HttpHeaders();
        loginHeaders.setContentType(MediaType.APPLICATION_JSON);
        String loginBody = """
                    {
                        "username": "prueba",
                        "password": "123456"
                    }
                """;
        HttpEntity<String> loginRequest = new HttpEntity<>(loginBody, loginHeaders);
        ResponseEntity<String> loginResponse = restTemplate.postForEntity(loginUrl, loginRequest, String.class);
        assertEquals(HttpStatus.OK, loginResponse.getStatusCode());
        return loginResponse.getBody();
    }

    @Test
    void testGetAllPatientsWithBearerToken() {
        String token = getBearerToken();
        String patientUrl = getBaseUrl() + "/patient";

        HttpHeaders patientHeaders = new HttpHeaders();
        patientHeaders.setContentType(MediaType.APPLICATION_JSON);
        patientHeaders.setBearerAuth(token);

        HttpEntity<String> patientRequest = new HttpEntity<>(patientHeaders);
        ResponseEntity<Patient[]> patientResponse = restTemplate.exchange(patientUrl, HttpMethod.GET, patientRequest,
                Patient[].class);

        assertEquals(HttpStatus.OK, patientResponse.getStatusCode());
        Patient[] patients = patientResponse.getBody();
        assertNotNull(patients);
        assertTrue(patients.length > 0);
        assertEquals("Firulais", patients[0].getName());
    }

    @Test
    void testCreatePatient() {
        String token = getBearerToken();
        String patientUrl = getBaseUrl() + "/patient";

        Patient newPatient = new Patient();
        newPatient.setName("Michi");
        newPatient.setSpecies("Gato");

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(token);

        HttpEntity<Patient> request = new HttpEntity<>(newPatient, headers);
        ResponseEntity<Patient> response = restTemplate.postForEntity(patientUrl, request, Patient.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertNotNull(response.getBody().getId());
        assertEquals("Michi", response.getBody().getName());
    }

    @Test
    void testGetPatientById() {
        String token = getBearerToken();

        // Encuentra paciente existente por la ID
        Patient firulais = patientRepository.findAll().iterator().next();
        String url = getBaseUrl() + "/patient/" + firulais.getId();

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        HttpEntity<String> request = new HttpEntity<>(headers);

        ResponseEntity<Patient> response = restTemplate.exchange(url, HttpMethod.GET, request, Patient.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(firulais.getId(), response.getBody().getId());
    }

    @Test
    void testDeletePatient() {
        String token = getBearerToken();
        
        // Encuentra paciente existente por la ID
        Patient firulais = patientRepository.findAll().iterator().next();
        String url = getBaseUrl() + "/patient/" + firulais.getId();

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token); 
        HttpEntity<String> request = new HttpEntity<>(headers);

        ResponseEntity<Void> response = restTemplate.exchange(url, HttpMethod.DELETE, request, Void.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        
        // Verifica que se eliminó correctamente
        assertFalse(patientRepository.findById(firulais.getId()).isPresent());
    }

    @Test
    void testGetAllPatientsWithoutToken() {
        String patientUrl = getBaseUrl() + "/patient";
        
        // Petición sin el header de Authorization
        ResponseEntity<String> response = restTemplate.getForEntity(patientUrl, String.class);

        // Debe retornar 403 Forbidden ya que la seguridad está activa
        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    }

    @Test
    void testGetAllPatientsWithInvalidToken() {
        String patientUrl = getBaseUrl() + "/patient";
        
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth("invalid.token.here"); 
        HttpEntity<String> request = new HttpEntity<>(headers);

        ResponseEntity<String> response = restTemplate.exchange(patientUrl, HttpMethod.GET, request, String.class);

        // Debe retornar 403 Forbidden por token mal formado
        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    }

    @WithMockUser
    @Test
    void getMvc() throws Exception {
        this.mvc.perform(get("/patient"))
            .andExpect(status().isOk());
    }
}