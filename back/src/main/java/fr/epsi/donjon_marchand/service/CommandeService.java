package fr.epsi.donjon_marchand.service;

import fr.epsi.donjon_marchand.dto.CommandeCreationDTO;
import fr.epsi.donjon_marchand.dto.LigneCommandeCreationDTO;
import fr.epsi.donjon_marchand.entity.Commande;
import fr.epsi.donjon_marchand.entity.LigneCommande;
import fr.epsi.donjon_marchand.entity.Objet;
import fr.epsi.donjon_marchand.entity.StatutCommande;
import fr.epsi.donjon_marchand.repository.CommandeRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CommandeService {

    private final CommandeRepository commandeRepository;
    private final ObjetService objetService;

    public CommandeService(CommandeRepository commandeRepository, ObjetService objetService) {
        this.commandeRepository = commandeRepository;
        this.objetService = objetService;
    }

    @Transactional
    public Commande passerCommande(CommandeCreationDTO dto) {
        Commande commande = new Commande();
        commande.setDateCreation(LocalDateTime.now());
        commande.setStatut(StatutCommande.EN_ATTENTE);

        for (LigneCommandeCreationDTO ligneDto : dto.lignes()) {
            Objet objet = objetService.trouverParId(ligneDto.objetId());

            if (objet.getQuantiteStock() < ligneDto.quantite()) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Stock insuffisant pour : " + objet.getNom());
            }
            objet.setQuantiteStock(objet.getQuantiteStock() - ligneDto.quantite());

            LigneCommande ligne = new LigneCommande();
            ligne.setCommande(commande);
            ligne.setObjet(objet);
            ligne.setQuantite(ligneDto.quantite());
            ligne.setPrixUnitaire(objet.getPrix());
            commande.getLignes().add(ligne);
        }
        return commandeRepository.save(commande);
    }

    public List<Commande> listerCommandes() {
        return commandeRepository.findAll();
    }

    public Commande trouverParId(Long id) {
        return commandeRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Commande introuvable : " + id));
    }
}
