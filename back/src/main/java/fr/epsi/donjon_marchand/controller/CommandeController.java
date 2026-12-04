package fr.epsi.donjon_marchand.controller;

import fr.epsi.donjon_marchand.dto.CommandeCreationDTO;
import fr.epsi.donjon_marchand.dto.CommandeDTO;
import fr.epsi.donjon_marchand.dto.LigneCommandeDTO;
import fr.epsi.donjon_marchand.entity.Commande;
import fr.epsi.donjon_marchand.entity.LigneCommande;
import fr.epsi.donjon_marchand.service.CommandeService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/commandes")
public class CommandeController {

    private final CommandeService commandeService;

    public CommandeController(CommandeService commandeService) {
        this.commandeService = commandeService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommandeDTO passer(@Valid @RequestBody CommandeCreationDTO dto) {
        return versDTO(commandeService.passerCommande(dto));
    }

    @GetMapping
    public List<CommandeDTO> lister() {
        return commandeService.listerCommandes().stream().map(this::versDTO).toList();
    }

    @GetMapping("/{id}")
    public CommandeDTO trouver(@PathVariable Long id) {
        return versDTO(commandeService.trouverParId(id));
    }

    private CommandeDTO versDTO(Commande commande) {
        List<LigneCommandeDTO> lignes = commande.getLignes().stream().map(this::versDTO).toList();
        return new CommandeDTO(commande.getId(), commande.getDateCreation(), commande.getStatut(), lignes);
    }

    private LigneCommandeDTO versDTO(LigneCommande ligne) {
        return new LigneCommandeDTO(ligne.getObjet().getId(), ligne.getObjet().getNom(),
                ligne.getQuantite(), ligne.getPrixUnitaire());
    }
}
