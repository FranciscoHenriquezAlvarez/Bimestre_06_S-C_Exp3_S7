package com.duoc.backend;

import com.duoc.backend.appointment.Appointment;
import com.duoc.backend.appointment.AppointmentRepository;
import com.duoc.backend.patient.Patient;
import com.duoc.backend.patient.PatientRepository;
import com.duoc.backend.user.User;
import com.duoc.backend.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.*;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

@ActiveProfiles("test")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class AppointmentControllerIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    private String getBaseUrl() {
        return "http://localhost:" + port;
    }

    @BeforeEach
    void setUp() {
        appointmentRepository.deleteAll();
        patientRepository.deleteAll();
        userRepository.deleteAll();

        // Crear usuario para login
        User testUser = new User();
        testUser.setUsername("prueba");
        testUser.setPassword("123456");
        testUser.setEnabled(true);
        userRepository.save(testUser);

        // Crear paciente base
        Patient patient = new Patient();
        patient.setName("Firulais");
        patientRepository.save(patient);
    }

    private String getBearerToken() {
        String loginUrl = getBaseUrl() + "/login";
        String loginBody = "{\"username\": \"prueba\", \"password\": \"123456\"}";
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<String> request = new HttpEntity<>(loginBody, headers);
        ResponseEntity<String> response = restTemplate.postForEntity(loginUrl, request, String.class);
        return response.getBody();
    }

    @Test
    void testCreateAppointmentWithPatient() {
        String token = getBearerToken();
        Patient patient = patientRepository.findAll().iterator().next();

        Appointment appointment = new Appointment();
        appointment.setDate(LocalDate.now());
        appointment.setTime(LocalTime.of(10, 0));
        appointment.setReason("Control");
        appointment.setPatient(patient); // Vínculo

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Appointment> request = new HttpEntity<>(appointment, headers);

        ResponseEntity<Appointment> response = restTemplate.postForEntity(getBaseUrl() + "/appointment", request, Appointment.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertNotNull(response.getBody().getPatient());
        assertEquals(patient.getId(), response.getBody().getPatient().getId());
    }
}
