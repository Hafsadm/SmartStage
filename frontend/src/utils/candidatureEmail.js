
const LIMITE_URL = 1800;

// 1. Preparation du contenu de l'email

export function preparerEmail(email, intitule, lettre) {

    const lignes = lettre.trim().split(/\r?\n/);

    let objet = `Candidature pour un stage - ${intitule}`;

    if (/^Objet\s*:/i.test(lignes[0])) {
        objet = lignes.shift().replace(/^Objet\s*:\s*/i, "");
    }

    const corps = lignes.join("\n").trim();

    const gmailBase =
        "https://mail.google.com/mail/?view=cm&fs=1"
        + "&to=" + encodeURIComponent(email)
        + "&su=" + encodeURIComponent(objet);

    const mailtoBase =
        "mailto:" + encodeURIComponent(email)
        + "?subject=" + encodeURIComponent(objet);

    const gmailComplet =
        gmailBase + "&body=" + encodeURIComponent(corps);

    const mailtoComplet =
        mailtoBase + "&body=" + encodeURIComponent(corps);

    const lettreLongue =
        gmailComplet.length > LIMITE_URL ||
        mailtoComplet.length > LIMITE_URL;

    return {
        objet,
        corps,
        lettreLongue,
        gmailUrl: lettreLongue ? gmailBase : gmailComplet,
        mailtoUrl: lettreLongue ? mailtoBase : mailtoComplet
    };
}

// 2. Ouverture de Gmail

export function ouvrirGmail(gmailUrl) {

    window.open(gmailUrl, "_blank", "noopener,noreferrer");
}

// 3. Copie dans le presse-papiers

export async function copierLettre(corps) {

    try {

        await navigator.clipboard.writeText(corps);

        return true;

    } catch (error) {

        return false;
    }
}

// 4. Ouverture de la messagerie par defaut

export function ouvrirMailto(mailtoUrl) {

    window.location.href = mailtoUrl;
}
