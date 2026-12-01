package tn.esprit.backend.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.backend.entity.Projet;
import tn.esprit.backend.entity.ProjetDetaille;
import tn.esprit.backend.repository.ProjetDetailleRepository;
import tn.esprit.backend.repository.ProjetRepository;
import tn.esprit.backend.service.impl.ProjetDetailleServiceImpl;
import tn.esprit.backend.service.impl.ProjetServiceImpl;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Tests unitaires des services Projet et ProjetDetaille.
 */
@ExtendWith(MockitoExtension.class)
class ProjetServicesTest {

    @Mock
    ProjetRepository projetRepository;
    @Mock
    ProjetDetailleRepository projetDetailleRepository;

    private Projet projet(Long id, String sujet) {
        Projet p = new Projet();
        p.setId(id);
        p.setSujet(sujet);
        return p;
    }

    // ---------- ProjetServiceImpl ----------

    @Test
    void projet_addEtGetAll() {
        ProjetServiceImpl service = new ProjetServiceImpl(projetRepository);
        Projet p = projet(null, "DevOps");
        when(projetRepository.save(p)).thenReturn(projet(1L, "DevOps"));
        when(projetRepository.findAll()).thenReturn(List.of(projet(1L, "DevOps")));

        assertEquals(1L, service.addProjet(p).getId());
        assertEquals(1, service.getAllProjets().size());
    }

    @Test
    void projet_getById_inexistant_retourneNull() {
        ProjetServiceImpl service = new ProjetServiceImpl(projetRepository);
        when(projetRepository.findById(9L)).thenReturn(Optional.empty());

        assertNull(service.getProjetById(9L));
    }

    @Test
    void projet_updateEtDelete() {
        ProjetServiceImpl service = new ProjetServiceImpl(projetRepository);
        Projet p = projet(1L, "Nouveau sujet");
        when(projetRepository.save(p)).thenReturn(p);

        assertEquals("Nouveau sujet", service.updateProjet(p).getSujet());
        service.deleteProjet(1L);
        verify(projetRepository).deleteById(1L);
    }

    // ---------- ProjetDetailleServiceImpl ----------

    @Test
    void projetDetaille_addEtGetById() {
        ProjetDetailleServiceImpl service = new ProjetDetailleServiceImpl(projetDetailleRepository, projetRepository);
        ProjetDetaille pd = new ProjetDetaille();
        pd.setId(1L);
        pd.setTechnologie("Spring Boot");
        pd.setCoutProvisoire(1500.0);
        pd.setDateDebut(LocalDate.of(2026, 12, 1));
        when(projetDetailleRepository.save(pd)).thenReturn(pd);
        when(projetDetailleRepository.findById(1L)).thenReturn(Optional.of(pd));

        assertEquals("Spring Boot", service.addProjetDetaille(pd).getTechnologie());
        assertEquals(1500.0, service.getProjetDetailleById(1L).getCoutProvisoire().doubleValue());
    }

    @Test
    void projetDetaille_assignAProjet() {
        ProjetDetailleServiceImpl service = new ProjetDetailleServiceImpl(projetDetailleRepository, projetRepository);
        ProjetDetaille pd = new ProjetDetaille();
        pd.setId(1L);
        when(projetDetailleRepository.findById(1L)).thenReturn(Optional.of(pd));
        when(projetRepository.findById(2L)).thenReturn(Optional.of(projet(2L, "CI/CD")));
        when(projetDetailleRepository.save(any(ProjetDetaille.class))).thenAnswer(inv -> inv.getArgument(0));

        ProjetDetaille resultat = service.assignProjetDetailleToProjet(1L, 2L);

        assertEquals(2L, resultat.getProjet().getId());
    }

    @Test
    void projetDetaille_parProjetEtSuppression() {
        ProjetDetailleServiceImpl service = new ProjetDetailleServiceImpl(projetDetailleRepository, projetRepository);
        when(projetDetailleRepository.findByProjetId(2L)).thenReturn(List.of(new ProjetDetaille(), new ProjetDetaille()));
        when(projetDetailleRepository.findAll()).thenReturn(List.of(new ProjetDetaille()));

        assertEquals(2, service.getProjetDetaillesByProjet(2L).size());
        assertEquals(1, service.getAllProjetsDetailles().size());
        service.deleteProjetDetaille(4L);
        verify(projetDetailleRepository).deleteById(4L);
    }
}
