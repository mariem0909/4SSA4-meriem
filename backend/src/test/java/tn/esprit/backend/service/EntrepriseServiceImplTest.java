package tn.esprit.backend.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.backend.entity.Entreprise;
import tn.esprit.backend.repository.EntrepriseRepository;
import tn.esprit.backend.service.impl.EntrepriseServiceImpl;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Tests unitaires du service Entreprise (Mockito : le repository est simulé,
 * aucune base de données n'est nécessaire).
 */
@ExtendWith(MockitoExtension.class)
class EntrepriseServiceImplTest {

    @Mock
    EntrepriseRepository entrepriseRepository;

    @InjectMocks
    EntrepriseServiceImpl entrepriseService;

    private Entreprise entreprise(Long id, String nom) {
        Entreprise e = new Entreprise();
        e.setId(id);
        e.setNom(nom);
        e.setAdresse("Tunis");
        return e;
    }

    @Test
    void addEntreprise_doitSauvegarderEtRetournerLEntreprise() {
        Entreprise e = entreprise(null, "ESPRIT");
        Entreprise sauvee = entreprise(1L, "ESPRIT");
        when(entrepriseRepository.save(e)).thenReturn(sauvee);

        Entreprise resultat = entrepriseService.addEntreprise(e);

        assertEquals(1L, resultat.getId());
        assertEquals("ESPRIT", resultat.getNom());
        verify(entrepriseRepository).save(e);
    }

    @Test
    void updateEntreprise_doitAppelerSave() {
        Entreprise e = entreprise(1L, "ESPRIT Ghazela");
        when(entrepriseRepository.save(e)).thenReturn(e);

        assertEquals("ESPRIT Ghazela", entrepriseService.updateEntreprise(e).getNom());
        verify(entrepriseRepository).save(e);
    }

    @Test
    void getEntrepriseById_existante() {
        when(entrepriseRepository.findById(1L)).thenReturn(Optional.of(entreprise(1L, "ESPRIT")));

        Entreprise resultat = entrepriseService.getEntrepriseById(1L);

        assertNotNull(resultat);
        assertEquals("ESPRIT", resultat.getNom());
    }

    @Test
    void getEntrepriseById_inexistante_retourneNull() {
        when(entrepriseRepository.findById(99L)).thenReturn(Optional.empty());

        assertNull(entrepriseService.getEntrepriseById(99L));
    }

    @Test
    void getAllEntreprises_retourneLaListe() {
        when(entrepriseRepository.findAll()).thenReturn(List.of(entreprise(1L, "A"), entreprise(2L, "B")));

        assertEquals(2, entrepriseService.getAllEntreprises().size());
    }

    @Test
    void deleteEntreprise_appelleDeleteById() {
        entrepriseService.deleteEntreprise(5L);

        verify(entrepriseRepository, times(1)).deleteById(5L);
    }
}
