package com.bigfive.keneya.controller;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.print.PageLayout;
import javafx.print.PrinterJob;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.transform.Scale;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

public class PatientDocumentsController {

    @FXML private TextField searchField;
    @FXML private ComboBox<String> membreCombo;
    @FXML private ComboBox<String> categorieCombo;
    @FXML private Label totalDocumentsLabel;

    @FXML private TableView<DocumentItem> documentsTable;
    @FXML private TableColumn<DocumentItem, String> colNomDocument;
    @FXML private TableColumn<DocumentItem, String> colMembre;
    @FXML private TableColumn<DocumentItem, String> colType;
    @FXML private TableColumn<DocumentItem, String> colDateAjout;
    @FXML private TableColumn<DocumentItem, String> colAuteur;
    @FXML private TableColumn<DocumentItem, String> colActions;
    @FXML private Label paginationInfoLabel;

    private final ObservableList<DocumentItem> tousLesDocuments = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        membreCombo.setItems(FXCollections.observableArrayList(
                "Tous les membres", "Jean Koné", "Mariam Koné", "Aya Koné", "Kévin Koné"
        ));
        membreCombo.setValue("Tous les membres");

        categorieCombo.setItems(FXCollections.observableArrayList(
                "Toutes les catégories", "Ordonnance", "Résultat d'analyse", "Compte rendu", "Certificat médical"
        ));
        categorieCombo.setValue("Toutes les catégories");

        colNomDocument.setCellValueFactory(d -> d.getValue().nomDocumentProperty());
        colMembre.setCellValueFactory(d -> d.getValue().membreProperty());
        colType.setCellValueFactory(d -> d.getValue().typeProperty());
        colDateAjout.setCellValueFactory(d -> d.getValue().dateAjoutProperty());
        colAuteur.setCellValueFactory(d -> d.getValue().auteurProperty());

        // Nom du document en bleu cliquable pour ouvrir l'aperçu
        colNomDocument.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String nomFichier, boolean empty) {
                super.updateItem(nomFichier, empty);
                if (empty || nomFichier == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                Label lien = new Label(nomFichier);
                lien.setStyle("-fx-text-fill: #2563EB; -fx-font-weight: bold; -fx-font-size: 13px; -fx-cursor: hand;");
                lien.setOnMouseClicked(e -> {
                    DocumentItem doc = getTableView().getItems().get(getIndex());
                    apercevoirDocument(doc);
                });
                setGraphic(lien);
            }
        });

        // Colonne Actions : Icône Œil (Aperçu) + Icône Téléchargement
        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnVoir = creerBoutonIcone(
                    "M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z M12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6z",
                    "Aperçu du document"
            );
            private final Button btnTelecharger = creerBoutonIcone(
                    "M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4 M7 10l5 5 5-5 M12 15V3",
                    "Télécharger le fichier"
            );

            {
                btnVoir.setOnAction(e -> {
                    DocumentItem doc = getTableView().getItems().get(getIndex());
                    apercevoirDocument(doc);
                });
                btnTelecharger.setOnAction(e -> {
                    DocumentItem doc = getTableView().getItems().get(getIndex());
                    telechargerDocument(doc, documentsTable.getScene().getWindow());
                });
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                    return;
                }
                HBox box = new HBox(6.0, btnVoir, btnTelecharger);
                box.setAlignment(Pos.CENTER_LEFT);
                setGraphic(box);
            }
        });

        searchField.textProperty().addListener((obs, oldVal, newVal) -> appliquerFiltres());
        membreCombo.setOnAction(e -> appliquerFiltres());
        categorieCombo.setOnAction(e -> appliquerFiltres());

        chargerDonneesInitiales();
        appliquerFiltres();
    }

    private Button creerBoutonIcone(String svgContent, String tooltipText) {
        SVGPath icon = new SVGPath();
        icon.setContent(svgContent);
        icon.setFill(Color.TRANSPARENT);
        icon.setStroke(Color.web("#475569"));
        icon.setStrokeWidth(1.7);
        icon.setScaleX(0.68);
        icon.setScaleY(0.68);

        Button btn = new Button();
        btn.setGraphic(icon);
        btn.setTooltip(new Tooltip(tooltipText));
        btn.setStyle("-fx-background-color: transparent; -fx-padding: 5px; -fx-background-radius: 6px; -fx-cursor: hand;");
        btn.setOnMouseEntered(e -> btn.setStyle("-fx-background-color: #EFF6FF; -fx-padding: 5px; -fx-background-radius: 6px; -fx-cursor: hand;"));
        btn.setOnMouseExited(e -> btn.setStyle("-fx-background-color: transparent; -fx-padding: 5px; -fx-background-radius: 6px; -fx-cursor: hand;"));
        return btn;
    }

    private void chargerDonneesInitiales() {
        tousLesDocuments.addAll(
                new DocumentItem(
                        "Ordonnance_Aya_180624.pdf", "Aya Koné", "Ordonnance", "18/06/2024", "Dr. Yao Kouassi",
                        "PRESCRIPTION MÉDICALE PÉDIATRIQUE\n\n" +
                                "• Paracétamol pédiatrique (15 mg/kg) : 1 dose toutes les 6 heures en cas de fièvre.\n" +
                                "• Sérum physiologique : lavage nasal 3 fois par jour pendant 5 jours.\n" +
                                "• Vitamine D3 : 2 gouttes chaque matin.\n\n" +
                                "Recommandations : Bonne hydratation et surveillance de la température. Rappel vaccin ROR à planifier.",
                        null
                ),
                new DocumentItem(
                        "Analyse_sanguine_Jean.pdf", "Jean Koné", "Résultat d'analyse", "12/05/2024", "Laboratoire PISAM",
                        "COMPTE RENDU D'ANALYSES BIOLOGIQUES\n\n" +
                                "• Hémoglobine : 14,8 g/dL  (Valeurs de réf. : 13,0 – 17,0 g/dL) — Normal\n" +
                                "• Leucocytes : 6 400 /mm³  (Valeurs de réf. : 4 000 – 10 000 /mm³) — Normal\n" +
                                "• Glycémie à jeun : 0,92 g/L  (Valeurs de réf. : 0,70 – 1,10 g/L) — Normal\n" +
                                "• Cholestérol total : 1,85 g/L  (Valeur souhaitable : < 2,00 g/L) — Normal\n\n" +
                                "Conclusion biologique : Bilan hématologique et métabolique conforme aux normes.",
                        null
                ),
                new DocumentItem(
                        "Compte_rendu_Mariam.pdf", "Mariam Koné", "Compte rendu", "10/04/2024", "Dr. A. N'Guessan",
                        "COMPTE RENDU DE CONSULTATION SPÉCIALISÉE\n\n" +
                                "• Motif : Bilan de contrôle annuel et suivi préventif.\n" +
                                "• Examen clinique : Constantes hémodynamiques stables (TA : 118/76 mmHg), auscultation cardio-pulmonaire sans anomalie.\n" +
                                "• Conduite à tenir : Maintien d'une activité physique régulière et contrôle de routine dans 6 mois.",
                        null
                ),
                new DocumentItem(
                        "Certificat_Kevin.pdf", "Kévin Koné", "Certificat médical", "05/03/2024", "Dr. Brou Koffi",
                        "CERTIFICAT MÉDICAL DE BONNE SANTÉ\n\n" +
                                "Je soussigné, Dr. Brou Koffi, Docteur en Médecine à la Clinique Danga (Abidjan), certifie avoir examiné ce jour l'enfant Kévin Koné (né le 18/01/2023).\n\n" +
                                "L'examen clinique complet ne révèle aucune contre-indication médicale à la vie en collectivité ni aux activités d'éveil.\n\n" +
                                "Certificat établi à la demande des parents pour servir et valoir ce que de droit.",
                        null
                )
        );
    }

    private void appliquerFiltres() {
        String recherche = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        String membre = membreCombo.getValue();
        String categorie = categorieCombo.getValue();

        List<DocumentItem> filtres = tousLesDocuments.stream()
                .filter(d -> recherche.isEmpty()
                        || d.getNomDocument().toLowerCase().contains(recherche)
                        || d.getAuteur().toLowerCase().contains(recherche)
                        || d.getMembre().toLowerCase().contains(recherche))
                .filter(d -> membre == null || "Tous les membres".equals(membre) || d.getMembre().equalsIgnoreCase(membre))
                .filter(d -> categorie == null || "Toutes les catégories".equals(categorie) || d.getType().equalsIgnoreCase(categorie))
                .collect(Collectors.toList());

        documentsTable.setItems(FXCollections.observableArrayList(filtres));
        documentsTable.refresh();

        int nbLignes = Math.max(filtres.size(), 1);
        double hauteurTable = 40.0 + (nbLignes * 46.0);
        documentsTable.setPrefHeight(hauteurTable);
        documentsTable.setMinHeight(hauteurTable);
        documentsTable.setMaxHeight(hauteurTable);

        totalDocumentsLabel.setText(tousLesDocuments.size() + " documents");
        if (filtres.isEmpty()) {
            paginationInfoLabel.setText("Aucun document trouvé");
        } else {
            paginationInfoLabel.setText("Affichage de 1 à " + filtres.size() + " sur " + filtres.size() + " éléments");
        }
    }

    /* =========================================================================
       APERÇU VISUEL DU DOCUMENT MÉDICAL + IMPRESSION + TÉLÉCHARGEMENT
       ========================================================================= */
    private void apercevoirDocument(DocumentItem doc) {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        if (documentsTable.getScene() != null) {
            modal.initOwner(documentsTable.getScene().getWindow());
        }
        modal.setTitle("KENEYA — Aperçu : " + doc.getNomDocument());

        VBox root = new VBox(16.0);
        root.setPadding(new Insets(20.0));
        root.setStyle("-fx-background-color: #F1F5F9;");

        // --- FEUILLE DU DOCUMENT MÉDICAL ---
        VBox feuilleDoc = new VBox(18.0);
        feuilleDoc.setPrefWidth(580.0);
        feuilleDoc.setPadding(new Insets(28.0));
        feuilleDoc.setStyle("-fx-background-color: #FFFFFF; -fx-border-color: #CBD5E1; " +
                "-fx-border-width: 1px; -fx-border-radius: 8px; -fx-background-radius: 8px;");

        // 1. En-tête du document
        HBox topHeader = new HBox();
        topHeader.setAlignment(Pos.TOP_LEFT);

        VBox blocBrand = new VBox(3.0);
        Label lblBrand = new Label("KENEYA");
        lblBrand.setStyle("-fx-font-size: 21px; -fx-font-weight: bold; -fx-text-fill: #1E3A8A;");
        Label lblSub = new Label("Coffre-fort Médical Familial Sécurisé");
        lblSub.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B;");
        blocBrand.getChildren().addAll(lblBrand, lblSub);

        Region spacerTop = new Region();
        HBox.setHgrow(spacerTop, Priority.ALWAYS);

        VBox blocType = new VBox(5.0);
        blocType.setAlignment(Pos.TOP_RIGHT);
        Label badgeCategorie = new Label(doc.getType().toUpperCase());
        badgeCategorie.setStyle("-fx-background-color: #EFF6FF; -fx-text-fill: #1E3A8A; " +
                "-fx-font-weight: bold; -fx-font-size: 11px; -fx-padding: 4px 10px; -fx-background-radius: 12px;");
        Label lblDate = new Label("Archivé le : " + doc.getDateAjout());
        lblDate.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748B;");
        blocType.getChildren().addAll(badgeCategorie, lblDate);

        topHeader.getChildren().addAll(blocBrand, spacerTop, blocType);

        // 2. Cartouche Patient & Auteur
        HBox metaBox = new HBox(24.0);
        metaBox.setPadding(new Insets(12.0, 16.0, 12.0, 16.0));
        metaBox.setStyle("-fx-background-color: #F8FAFC; -fx-border-color: #E2E8F0; " +
                "-fx-border-radius: 6px; -fx-background-radius: 6px;");

        VBox colPatient = new VBox(3.0);
        HBox.setHgrow(colPatient, Priority.ALWAYS);
        Label pTit = new Label("PATIENT CONCERNÉ");
        pTit.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #64748B;");
        Label pNom = new Label(doc.getMembre());
        pNom.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");
        Label pFichier = new Label("Fichier : " + doc.getNomDocument());
        pFichier.setStyle("-fx-font-size: 11px; -fx-text-fill: #2563EB;");
        colPatient.getChildren().addAll(pTit, pNom, pFichier);

        VBox colAuteur = new VBox(3.0);
        HBox.setHgrow(colAuteur, Priority.ALWAYS);
        Label aTit = new Label("ÉMIS PAR");
        aTit.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #64748B;");
        Label aNom = new Label(doc.getAuteur());
        aNom.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");
        Label aVille = new Label("Abidjan, Côte d'Ivoire");
        aVille.setStyle("-fx-font-size: 11px; -fx-text-fill: #475569;");
        colAuteur.getChildren().addAll(aTit, aNom, aVille);

        metaBox.getChildren().addAll(colPatient, colAuteur);

        // 3. Zone de contenu du document (Image importée OU Aperçu structuré du document)
        VBox bodyBox = new VBox(10.0);
        bodyBox.setPadding(new Insets(16.0));
        bodyBox.setStyle("-fx-background-color: #FFFFFF; -fx-border-color: #E2E8F0; " +
                "-fx-border-radius: 6px; -fx-background-radius: 6px;");

        boolean imageAffichee = false;
        File fichierLocal = doc.getFichierLocal();
        if (fichierLocal != null && fichierLocal.exists()) {
            String lower = fichierLocal.getName().toLowerCase();
            if (lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
                Image img = new Image(fichierLocal.toURI().toString());
                ImageView imageView = new ImageView(img);
                imageView.setFitWidth(490.0);
                imageView.setFitHeight(280.0);
                imageView.setPreserveRatio(true);
                imageView.setSmooth(true);
                StackPane imgWrapper = new StackPane(imageView);
                bodyBox.getChildren().add(imgWrapper);
                imageAffichee = true;
            }
        }

        if (!imageAffichee) {
            Label lblContenu = new Label(doc.getContenuApercu());
            lblContenu.setWrapText(true);
            lblContenu.setStyle("-fx-font-size: 13px; -fx-text-fill: #1E293B; -fx-line-spacing: 3px;");
            bodyBox.getChildren().add(lblContenu);
        }

        // 4. Pied de page avec signature numérique
        HBox signatureRow = new HBox();
        signatureRow.setAlignment(Pos.CENTER_LEFT);
        Label lblVerif = new Label("Document authentifié · Archivage numérique KENEYA");
        lblVerif.setStyle("-fx-font-size: 11px; -fx-text-fill: #94A3B8;");
        Region spSign = new Region();
        HBox.setHgrow(spSign, Priority.ALWAYS);
        Label lblCachet = new Label("Signé : " + doc.getAuteur());
        lblCachet.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #1E3A8A;");
        signatureRow.getChildren().addAll(lblVerif, spSign, lblCachet);

        feuilleDoc.getChildren().addAll(topHeader, metaBox, bodyBox, signatureRow);

        // --- BARRE D'ACTIONS EN BAS ---
        HBox actionBar = new HBox(10.0);
        actionBar.setAlignment(Pos.CENTER_RIGHT);

        Button btnImprimer = new Button("Imprimer");
        btnImprimer.getStyleClass().add("bouton-secondaire");
        btnImprimer.setOnAction(e -> imprimerDocument(feuilleDoc, modal));

        Button btnTelecharger = new Button("Télécharger");
        btnTelecharger.getStyleClass().add("bouton-primaire");
        btnTelecharger.setOnAction(e -> telechargerDocument(doc, modal));

        Button btnFermer = new Button("Fermer");
        btnFermer.getStyleClass().add("bouton-secondaire");
        btnFermer.setOnAction(e -> modal.close());

        actionBar.getChildren().addAll(btnImprimer, btnTelecharger, btnFermer);

        root.getChildren().addAll(feuilleDoc, actionBar);
        Scene scene = new Scene(root);
        if (getClass().getResource("/css/style.css") != null) {
            scene.getStylesheets().add(getClass().getResource("/css/style.css").toExternalForm());
        }
        modal.setScene(scene);
        modal.setResizable(false);
        modal.show();
    }

    private void imprimerDocument(Node feuilleNode, Window owner) {
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job == null) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("KENEYA — Impression");
            alert.setHeaderText("Aucune imprimante détectée");
            alert.setContentText("Aucune imprimante n'est configurée sur cet ordinateur.");
            alert.showAndWait();
            return;
        }

        if (job.showPrintDialog(owner)) {
            PageLayout pageLayout = job.getJobSettings().getPageLayout();
            double nodeWidth = feuilleNode.getBoundsInParent().getWidth();
            double scaleFactor = (nodeWidth > 0 && pageLayout.getPrintableWidth() < nodeWidth)
                    ? pageLayout.getPrintableWidth() / nodeWidth
                    : 1.0;

            Scale scale = new Scale(scaleFactor, scaleFactor);
            feuilleNode.getTransforms().add(scale);

            try {
                if (job.printPage(feuilleNode)) {
                    job.endJob();
                }
            } finally {
                feuilleNode.getTransforms().remove(scale);
            }
        }
    }

    private void telechargerDocument(DocumentItem doc, Window owner) {
        FileChooser saver = new FileChooser();
        saver.setTitle("Enregistrer le document médical");
        saver.setInitialFileName(doc.getNomDocument());
        File destination = saver.showSaveDialog(owner);

        if (destination != null) {
            try {
                if (doc.getFichierLocal() != null && doc.getFichierLocal().exists()) {
                    Files.copy(doc.getFichierLocal().toPath(), destination.toPath(), StandardCopyOption.REPLACE_EXISTING);
                } else {
                    String exportTexte = "KENEYA — DOCUMENT MÉDICAL\n"
                            + "Fichier : " + doc.getNomDocument() + "\n"
                            + "Patient : " + doc.getMembre() + "\n"
                            + "Catégorie : " + doc.getType() + "\n"
                            + "Date : " + doc.getDateAjout() + "\n"
                            + "Auteur : " + doc.getAuteur() + "\n\n"
                            + doc.getContenuApercu();
                    Files.writeString(destination.toPath(), exportTexte);
                }

                Alert ok = new Alert(Alert.AlertType.INFORMATION);
                ok.setTitle("KENEYA — Téléchargement terminé");
                ok.setHeaderText("Document enregistré avec succès");
                ok.setContentText("Emplacement : " + destination.getAbsolutePath());
                ok.showAndWait();
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    @FXML
    private void handleAjouterDocument() {
        Dialog<DocumentItem> dialog = new Dialog<>();
        dialog.setTitle("KENEYA — Ajouter un document");
        dialog.setHeaderText("Archiver un nouveau document médical");

        ButtonType btnEnregistrer = new ButtonType("Enregistrer", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnEnregistrer, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        AtomicReference<File> fichierChoisiRef = new AtomicReference<>(null);

        TextField nomFichierField = new TextField();
        nomFichierField.setPromptText("Ex: Ordonnance_Jean_141226.pdf");

        Button btnParcourir = new Button("Parcourir...");
        btnParcourir.getStyleClass().add("bouton-secondaire");
        btnParcourir.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Sélectionner un document médical");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Documents PDF / Images", "*.pdf", "*.png", "*.jpg", "*.jpeg"));
            File fichier = chooser.showOpenDialog(dialog.getOwner());
            if (fichier != null) {
                fichierChoisiRef.set(fichier);
                nomFichierField.setText(fichier.getName());
            }
        });

        HBox fichierBox = new HBox(8.0, nomFichierField, btnParcourir);

        ComboBox<String> membreSelect = new ComboBox<>();
        membreSelect.getItems().addAll("Jean Koné", "Mariam Koné", "Aya Koné", "Kévin Koné");
        membreSelect.setValue("Jean Koné");

        ComboBox<String> typeSelect = new ComboBox<>();
        typeSelect.getItems().addAll("Ordonnance", "Résultat d'analyse", "Compte rendu", "Certificat médical");
        typeSelect.setValue("Ordonnance");

        TextField auteurField = new TextField();
        auteurField.setPromptText("Ex: Dr. Brou Koffi / Laboratoire PISAM");

        grid.add(new Label("Fichier * :"), 0, 0); grid.add(fichierBox, 1, 0);
        grid.add(new Label("Membre concerné :"), 0, 1); grid.add(membreSelect, 1, 1);
        grid.add(new Label("Catégorie :"), 0, 2); grid.add(typeSelect, 1, 2);
        grid.add(new Label("Auteur / Établissement :"), 0, 3); grid.add(auteurField, 1, 3);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(btn -> {
            if (btn == btnEnregistrer && !nomFichierField.getText().trim().isEmpty()) {
                String nom = nomFichierField.getText().trim();
                if (!nom.contains(".")) nom += ".pdf";
                String auteur = auteurField.getText().trim().isEmpty() ? "Dr. Brou Koffi" : auteurField.getText().trim();
                String dateAujourdhui = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
                String apercu = "DOCUMENT MÉDICAL NUMÉRISÉ (" + typeSelect.getValue().toUpperCase() + ")\n\n"
                        + "Document archivé dans l'espace santé de " + membreSelect.getValue() + ".\n"
                        + "Praticien / Établissement émetteur : " + auteur + ".\n"
                        + "Fichier d'origine : " + nom + ".";
                return new DocumentItem(nom, membreSelect.getValue(), typeSelect.getValue(), dateAujourdhui, auteur, apercu, fichierChoisiRef.get());
            }
            return null;
        });

        Optional<DocumentItem> resultat = dialog.showAndWait();
        resultat.ifPresent(nouveau -> {
            tousLesDocuments.add(0, nouveau);
            appliquerFiltres();
        });
    }

    public static class DocumentItem {
        private final SimpleStringProperty nomDocument;
        private final SimpleStringProperty membre;
        private final SimpleStringProperty type;
        private final SimpleStringProperty dateAjout;
        private final SimpleStringProperty auteur;
        private final String contenuApercu;
        private final File fichierLocal;

        public DocumentItem(String nomDocument, String membre, String type, String dateAjout,
                            String auteur, String contenuApercu, File fichierLocal) {
            this.nomDocument = new SimpleStringProperty(nomDocument);
            this.membre = new SimpleStringProperty(membre);
            this.type = new SimpleStringProperty(type);
            this.dateAjout = new SimpleStringProperty(dateAjout);
            this.auteur = new SimpleStringProperty(auteur);
            this.contenuApercu = contenuApercu;
            this.fichierLocal = fichierLocal;
        }

        public String getNomDocument() { return nomDocument.get(); }
        public SimpleStringProperty nomDocumentProperty() { return nomDocument; }

        public String getMembre() { return membre.get(); }
        public SimpleStringProperty membreProperty() { return membre; }

        public String getType() { return type.get(); }
        public SimpleStringProperty typeProperty() { return type; }

        public String getDateAjout() { return dateAjout.get(); }
        public SimpleStringProperty dateAjoutProperty() { return dateAjout; }

        public String getAuteur() { return auteur.get(); }
        public SimpleStringProperty auteurProperty() { return auteur; }

        public String getContenuApercu() { return contenuApercu; }
        public File getFichierLocal() { return fichierLocal; }
    }
}