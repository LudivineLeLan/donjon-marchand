package fr.epsi.donjon_marchand.service;

import fr.epsi.donjon_marchand.entity.Objet;
import fr.epsi.donjon_marchand.repository.ObjetRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ObjetService {

    private final ObjetRepository objetRepository;

    public ObjetService(ObjetRepository objetRepository) {
        this.objetRepository = objetRepository;
    }

    public List<Objet> listerCatalogue() {
        return objetRepository.findAll();
    }

    public Objet trouverParId(Long id) {
        return objetRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Objet introuvable : " + id));
    }

    public Objet creer(Objet objet) {
        objet.setId(null); // force un INSERT, même si le client envoie un id
        return objetRepository.save(objet);
    }

    public Objet modifier(Long id, Objet donnees) {
        Objet existant = trouverParId(id); // 404 si absent
        existant.setNom(donnees.getNom());
        existant.setDescription(donnees.getDescription());
        existant.setPrix(donnees.getPrix());
        existant.setQuantiteStock(donnees.getQuantiteStock());
        return objetRepository.save(existant);
    }

    public void supprimer(Long id) {
        if (!objetRepository.existsById(id)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Objet introuvable : " + id);
        }
        objetRepository.deleteById(id);
    }
}