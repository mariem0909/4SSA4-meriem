package tn.esprit.backend.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.backend.entity.Entreprise;
import tn.esprit.backend.entity.Equipe;
import tn.esprit.backend.entity.Projet;
import tn.esprit.backend.repository.EntrepriseRepository;
import tn.esprit.backend.repository.EquipeRepository;
import tn.esprit.backend.repository.ProjetRepository;
import tn.esprit.backend.service.impl.EquipeServiceImpl;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EquipeServiceImplTest {

    @Mock
    EquipeRepository equipeRepository;
    @Mock
    EntrepriseRepository entrepriseRepository;
    @Mock
    ProjetRepository projetRepository;

    @InjectMocks
    EquipeServiceImpl equipeService;

    private Equipe equipe(Long id, String nom) {
        // constructeur vide : la liste "projets" est initialisée (contrairement au @Builder)
        Equipe e = new Equipe();
        e.setId(id);
        e.setNom(nom);
        e.setSpecialite("DevOps");
        return e;
    }

    @Test
    void addEquipe_doitSauvegarder() {
        Equipe e = equipe(null, "Team A");
        when(equipeRepository.save(e)).thenReturn(equipe(1L, "Team A"));

        assertEquals(1L, equipeService.addEquipe(e).getId());
    }

    @Test
    void getAllEquipes_retourneLaListe() {
        when(equipeRepository.findAll()).thenReturn(List.of(equipe(1L, "A"), equipe(2L, "B"), equipe(3L, "C")));

        assertEquals(3, equipeService.getAllEquipes().size());
    }

    @Test
    void getEquipeById_inexistante_retourneNull() {
        when(equipeRepository.findById(42L)).thenReturn(Optional.empty());

        assertNull(equipeService.getEquipeById(42L));
    }

    @Test
    void getEquipesByEntreprise_delegueAuRepository() {
        when(equipeRepository.findByEntrepriseId(7L)).thenReturn(List.of(equipe(1L, "A")));

        assertEquals(1, equipeService.getEquipesByEntreprise(7L).size());
        verify(equipeRepository).findByEntrepriseId(7L);
    }

    @Test
    void assignEquipeToEntreprise_lieLEquipeALEntreprise() {
        Equipe e = equipe(1L, "Team A");
        Entreprise ent = new Entreprise();
        ent.setId(10L);
        ent.setNom("ESPRIT");
        when(equipeRepository.findById(1L)).thenReturn(Optional.of(e));
        when(entrepriseRepository.findById(10L)).thenReturn(Optional.of(ent));
        when(equipeRepository.save(any(Equipe.class))).thenAnswer(inv -> inv.getArgument(0));

        Equipe resultat = equipeService.assignEquipeToEntreprise(1L, 10L);

        assertNotNull(resultat.getEntreprise());
        assertEquals("ESPRIT", resultat.getEntreprise().getNom());
    }

    @Test
    void assignEquipeToProjet_ajouteLeProjetALaListe() {
        Equipe e = equipe(1L, "Team A");
        Projet p = new Projet();
        p.setId(20L);
        p.setSujet("Chaine CI/CD");
        when(equipeRepository.findById(1L)).thenReturn(Optional.of(e));
        when(projetRepository.findById(20L)).thenReturn(Optional.of(p));
        when(equipeRepository.save(any(Equipe.class))).thenAnswer(inv -> inv.getArgument(0));

        Equipe resultat = equipeService.assignEquipeToProjet(1L, 20L);

        assertEquals(1, resultat.getProjets().size());
        assertEquals("Chaine CI/CD", resultat.getProjets().get(0).getSujet());
    }

    @Test
    void deleteEquipe_appelleDeleteById() {
        equipeService.deleteEquipe(3L);

        verify(equipeRepository).deleteById(3L);
    }
}
