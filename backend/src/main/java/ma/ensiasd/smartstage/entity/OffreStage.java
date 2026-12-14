package ma.ensiasd.smartstage.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Offre de stage collectée (scraping ou saisie). urlUnique évite les doublons de source. */
@Entity
@Table(name = "offre_stage")
public class OffreStage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "titre", nullable = false, length = 200)
    private String titre;

    @Column(name = "entreprise", nullable = false, length = 150)
    private String entreprise;

    @Column(name = "ville", length = 100)
    private String ville;

    @Column(name = "description", columnDefinition = "text")
    private String description;

    @Column(name = "url_unique", nullable = false, unique = true, length = 500)
    private String urlUnique;

    @Column(name = "email_contact", length = 180)
    private String emailContact;

    @Column(name = "source", length = 50)
    private String source;

    @Column(name = "date_publication", nullable = false)
    private LocalDateTime datePublication;

    @PrePersist
    void avantInsertion() {
        if (emailContact != null) {
            emailContact = emailContact.trim().toLowerCase();
        }
        if (datePublication == null) {
            datePublication = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public String getTitre() {
        return titre;
    }

    public void setTitre(String titre) {
        this.titre = titre;
    }

    public String getEntreprise() {
        return entreprise;
    }

    public void setEntreprise(String entreprise) {
        this.entreprise = entreprise;
    }

    public String getVille() {
        return ville;
    }

    public void setVille(String ville) {
        this.ville = ville;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getUrlUnique() {
        return urlUnique;
    }

    public void setUrlUnique(String urlUnique) {
        this.urlUnique = urlUnique;
    }

    public String getEmailContact() {
        return emailContact;
    }

    public void setEmailContact(String emailContact) {
        this.emailContact = emailContact;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public LocalDateTime getDatePublication() {
        return datePublication;
    }

    public void setDatePublication(LocalDateTime datePublication) {
        this.datePublication = datePublication;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof OffreStage other)) {
            return false;
        }
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
