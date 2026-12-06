package fr.epsi.donjon_marchand.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.epsi.donjon_marchand.dto.CommandeCreationDTO;
import fr.epsi.donjon_marchand.dto.LigneCommandeCreationDTO;
import fr.epsi.donjon_marchand.entity.Commande;
import fr.epsi.donjon_marchand.entity.Objet;
import fr.epsi.donjon_marchand.repository.CommandeRepository;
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
class CommandeServiceTest {

    @Mock private CommandeRepository commandeRepository;
    @Mock private ObjetService objetService;
    @InjectMocks private CommandeService commandeService;

    @Test
    void passerCommandeFigeLePrixEtRetireLeStock() {
        Objet potion = new Objet();
        potion.setPrix(12.5);
        potion.setQuantiteStock(10);
        when(objetService.trouverParId(1L)).thenReturn(potion);
        when(commandeRepository.save(any(Commande.class))).thenAnswer(appel -> appel.getArgument(0));
        CommandeCreationDTO dto = new CommandeCreationDTO(List.of(new LigneCommandeCreationDTO(1L, 3)));

        Commande commande = commandeService.passerCommande(dto);

        assertEquals(12.5, commande.getLignes().get(0).getPrixUnitaire());
        assertEquals(7, potion.getQuantiteStock());
    }

    @Test
    void passerCommandeDeToutLeStockRestant() {
        Objet epee = new Objet();
        epee.setPrix(100.0);
        epee.setQuantiteStock(2);
        when(objetService.trouverParId(2L)).thenReturn(epee);
        when(commandeRepository.save(any(Commande.class))).thenAnswer(appel -> appel.getArgument(0));
        CommandeCreationDTO dto = new CommandeCreationDTO(List.of(new LigneCommandeCreationDTO(2L, 2)));

        commandeService.passerCommande(dto);

        assertEquals(0, epee.getQuantiteStock());
    }

    @Test
    void passerCommandeAuDelaDuStockEstRefusee() {
        Objet epee = new Objet();
        epee.setNom("Epee");
        epee.setQuantiteStock(2);
        when(objetService.trouverParId(2L)).thenReturn(epee);
        CommandeCreationDTO dto = new CommandeCreationDTO(List.of(new LigneCommandeCreationDTO(2L, 3)));

        assertThrows(ResponseStatusException.class, () -> commandeService.passerCommande(dto));
        verify(commandeRepository, never()).save(any());
    }

    @Test
    void passerCommandeDUnObjetInexistantEstRefusee() {
        when(objetService.trouverParId(99L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Objet introuvable : 99"));
        CommandeCreationDTO dto = new CommandeCreationDTO(List.of(new LigneCommandeCreationDTO(99L, 1)));

        ResponseStatusException erreur = assertThrows(ResponseStatusException.class,
                () -> commandeService.passerCommande(dto));

        assertEquals(HttpStatus.NOT_FOUND, erreur.getStatusCode());
        verify(commandeRepository, never()).save(any());
    }

    @Test
    void trouverUneCommandeInexistanteEstRefusee() {
        when(commandeRepository.findById(42L)).thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class, () -> commandeService.trouverParId(42L));
    }
}
