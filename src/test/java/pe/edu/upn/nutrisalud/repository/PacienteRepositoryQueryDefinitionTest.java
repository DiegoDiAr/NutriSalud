package pe.edu.upn.nutrisalud.repository;

import jakarta.persistence.NamedQuery;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.edu.upn.nutrisalud.entity.Paciente;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PacienteRepositoryQueryDefinitionTest {

    @Test
    void repositoryConservaJpaRepository() {
        assertTrue(JpaRepository.class.isAssignableFrom(PacienteRepository.class));
    }

    @Test
    void busquedaPorNombreEsJpqlParametrizada() throws NoSuchMethodException {
        Method metodo = PacienteRepository.class.getMethod("buscarPorNombre", String.class);
        Query query = metodo.getAnnotation(Query.class);
        Param param = metodo.getParameters()[0].getAnnotation(Param.class);

        assertNotNull(query);
        assertFalse(query.nativeQuery());
        assertTrue(query.value().contains(":texto"));
        assertFalse(query.value().contains("+ texto"));
        assertEquals("texto", param.value());
    }

    @Test
    void busquedaPorHemoglobinaUsaNamedQueryRealYParametroEnlazado() throws NoSuchMethodException {
        NamedQuery namedQuery = Paciente.class.getAnnotation(NamedQuery.class);
        Method metodo = PacienteRepository.class.getMethod("buscarPorHemoglobinaMenorA", Double.class);
        Query query = metodo.getAnnotation(Query.class);
        Param param = metodo.getParameters()[0].getAnnotation(Param.class);

        assertNotNull(namedQuery);
        assertEquals("Paciente.buscarPorHemoglobinaMenorA", namedQuery.name());
        assertTrue(namedQuery.query().contains(":valor"));
        assertEquals("Paciente.buscarPorHemoglobinaMenorA", query.name());
        assertEquals("valor", param.value());
    }
}
