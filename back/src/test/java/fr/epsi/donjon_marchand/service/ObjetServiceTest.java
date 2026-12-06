package fr.epsi.donjon_marchand.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.epsi.donjon_marchand.entity.Objet;
import fr.epsi.donjon_marchand.repository.ObjetRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class ObjetServiceTest {

    @Mock private ObjetRepository objetRepository;
    @InjectMocks private ObjetService objetService;

    @Test
    void listerCatalogueRenvoieLesObjetsDuRepository() {
        Objet potion = objet("Potion", 12.5, 4);
        when(objetRepository.findAll()).thenReturn(List.of(potion));

        List<Objet> catalogue = objetService.listerCatalogue();

        assertEquals(1, catalogue.size());
        assertEquals("Potion", catalogue.get(0).getNom());
    }

    @Test
    void listerUnCatalogueVideRenvoieUneListeVide() {
        when(objetRepository.findAll()).thenReturn(List.of());

        assertTrue(objetService.listerCatalogue().isEmpty());
    }

    @Test
    void trouverParIdRenvoieLObjetExistant() {
        Objet epee = objet("Epee de Dragan", 42.0, 1);
        when(objetRepository.findById(1L)).thenReturn(Optional.of(epee));

        Objet resultat = objetService.trouverParId(1L);

        assertEquals("Epee de Dragan", resultat.getNom());
    }

    @Test
    void trouverUnObjetInexistantLeveUne404() {
        when(objetRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException erreur = assertThrows(ResponseStatusException.class,
                () -> objetService.trouverParId(99L));

        assertEquals(HttpStatus.NOT_FOUND, erreur.getStatusCode());
    }

    @Test
    void creerUnObjetValideLeSauvegarde() {
        Objet potion = objet("Potion", 12.5, 4);
        when(objetRepository.save(potion)).thenReturn(potion);

        Objet resultat = objetService.creer(potion);

        assertEquals("Potion", resultat.getNom());
        verify(objetRepository).save(potion);
    }

    @Test
    void creerIgnoreLIdEnvoyeParLeClient() {
        Objet potion = objet("Potion", 12.5, 4);
        potion.setId(42L);
        when(objetRepository.save(potion)).thenReturn(potion);

        objetService.creer(potion);

        assertNull(potion.getId());
    }

    @Test
    void modifierMetAJourToutesLesValeurs() {
        Objet existant = objet("Potion", 12.5, 4);
        when(objetRepository.findById(1L)).thenReturn(Optional.of(existant));
        when(objetRepository.save(existant)).thenReturn(existant);

        Objet resultat = objetService.modifier(1L, objet("Grande potion", 20.0, 2));

        assertEquals("Grande potion", resultat.getNom());
        assertEquals(20.0, resultat.getPrix());
        assertEquals(2, resultat.getQuantiteStock());
    }

    @Test
    void modifierLeStockAZeroEstAccepte() {
        Objet existant = objet("Potion", 12.5, 4);
        when(objetRepository.findById(1L)).thenReturn(Optional.of(existant));
        when(objetRepository.save(existant)).thenReturn(existant);

        Objet resultat = objetService.modifier(1L, objet("Potion", 12.5, 0));

        assertEquals(0, resultat.getQuantiteStock());
    }

    @Test
    void modifierUnObjetInexistantEstRefuse() {
        when(objetRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class,
                () -> objetService.modifier(99L, objet("Potion", 12.5, 4)));
        verify(objetRepository, never()).save(any());
    }

    @Test
    void supprimerUnObjetExistantLeSupprime() {
        when(objetRepository.existsById(1L)).thenReturn(true);

        objetService.supprimer(1L);

        verify(objetRepository).deleteById(1L);
    }

    @Test
    void supprimerUnObjetInexistantEstRefuse() {
        when(objetRepository.existsById(99L)).thenReturn(false);

        ResponseStatusException erreur = assertThrows(ResponseStatusException.class,
                () -> objetService.supprimer(99L));

        assertEquals(HttpStatus.NOT_FOUND, erreur.getStatusCode());
        verify(objetRepository, never()).deleteById(any());
    }

    private static Objet objet(String nom, double prix, int quantiteStock) {
        Objet objet = new Objet();
        objet.setNom(nom);
        objet.setDescription(nom);
        objet.setPrix(prix);
        objet.setQuantiteStock(quantiteStock);
        return objet;
    }
}
