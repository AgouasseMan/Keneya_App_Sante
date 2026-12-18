package com.bigfive.keneya.controller;

import com.bigfive.keneya.dao.AdminDAO;
import com.bigfive.keneya.dao.MedecinDAO;
import com.bigfive.keneya.dao.PatientDAO;
import com.bigfive.keneya.util.NotificationItem;
import com.bigfive.keneya.util.SessionManager;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.SVGPath;
import javafx.stage.Popup;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class MainLayoutController {

    private static MainLayoutController instance;

    @FXML private VBox menuContainer;
    @FXML private StackPane contentArea;
    @FXML private Label pageTitleLabel;
    @FXML private Label breadcrumbLabel;
    @FXML private Label roleBadgeLabel;
    @FXML private Label sidebarUserLabel;
    @FXML private Label sidebarAvatarLabel;
    @FXML private Label userNameLabel;
    @FXML private Label topAvatarLabel;
    @FXML private Label topRoleLabel;

    @FXML private StackPane notifButton;
    @FXML private Label notifBadgeLabel;
    @FXML private HBox topProfilBox;

    private final List<Button> menuButtons = new ArrayList<>();
    private final AdminDAO adminDAO = new AdminDAO();
    private final MedecinDAO medecinDAO = new MedecinDAO();
    private final PatientDAO patientDAO = new PatientDAO();
    private String espaceLabel = "Espace Famille";
    private String currentRole = "PATIENT";
    private String currentFxmlPath = "/fxml/patient_dashboard.fxml";
    private String currentPageTitle = "Tableau de bord";
    private int currentMenuIndex = 0;
    private int dernierNbNotifications = -1;
    private Timeline syncTimeline;
    private boolean notificationsLues = false;
    private Popup activePopup;

    public static MainLayoutController getInstance() {
        return instance;
    }

    @FXML
    public void initialize() {
        instance = this;
        if (SessionManager.estConnecte()) {
            setRole(SessionManager.getRole());
        }
        demarrerSynchronisationPeriodique();
    }

    private void demarrerSynchronisationPeriodique() {
        if (syncTimeline != null) {
            syncTimeline.stop();
        }
        syncTimeline = new Timeline(new KeyFrame(Duration.seconds(8), e -> {
            if (SessionManager.estConnecte()) {
                actualiserBadgeNotificationsAsync();
            }
        }));
        syncTimeline.setCycleCount(Timeline.INDEFINITE);
        syncTimeline.play();
    }

    @FXML
    private void handleActualiserVue() {
        if (currentFxmlPath != null) {
            chargerVue(currentFxmlPath, currentPageTitle, currentMenuIndex);
        }
    }

    public void setRole(String role) {
        String r = (role == null) ? "PATIENT" : role.trim().toUpperCase().replace("É", "E").replace("È", "E");
        notificationsLues = false;

        if (r.contains("MEDECIN")) {
            this.currentRole = "MEDECIN";
            espaceLabel = "Espace Médecin";
            roleBadgeLabel.setText("Espace Médecin");
            topRoleLabel.setText("Médecin");
            construireMenuMedecin();
            chargerVue("/fxml/medecin_dashboard.fxml", "Tableau de bord", 0);
        } else if (r.contains("ADMIN")) {
            this.currentRole = "ADMIN";
            espaceLabel = "Administration";
            roleBadgeLabel.setText("Administration");
            topRoleLabel.setText("Administrateur");
            construireMenuAdmin();
            chargerVue("/fxml/admin_dashboard.fxml", "Vue d'ensemble", 0);
        } else {
            this.currentRole = "PATIENT";
            boolean estFamille = SessionManager.getIdFamille() > 0;
            espaceLabel = estFamille ? "Espace Famille" : "Espace Patient";
            roleBadgeLabel.setText(espaceLabel);
            topRoleLabel.setText(estFamille ? "Patient · Famille" : "Patient");
            construireMenuPatient();
            chargerVue("/fxml/patient_dashboard.fxml", "Tableau de bord", 0);
        }

        if (SessionManager.estConnecte() && SessionManager.getNomComplet() != null) {
            mettreAJourNomUtilisateur(SessionManager.getNomComplet());
        }
        actualiserBadgeNotifications();
    }

    private List<NotificationItem> chargerNotificationsBd() {
        try {
            if ("ADMIN".equals(currentRole)) {
                return adminDAO.listerNotificationsAdmin();
            } else if ("MEDECIN".equals(currentRole) && SessionManager.getIdMedecin() > 0) {
                return medecinDAO.listerNotificationsMedecin(SessionManager.getIdMedecin());
            } else if (SessionManager.estPatientActif()) {
                return patientDAO.listerNotificationsPatient(SessionManager.getIdFamille(), SessionManager.getIdMembre());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return List.of();
    }

    private void actualiserBadgeNotifications() {
        actualiserBadgeNotificationsAsync();
    }

    private void actualiserBadgeNotificationsAsync() {
        Thread t = new Thread(() -> {
            List<NotificationItem> notifs = chargerNotificationsBd();
            Platform.runLater(() -> {
                if (dernierNbNotifications >= 0 && notifs.size() > dernierNbNotifications) {
                    notificationsLues = false;
                }
                dernierNbNotifications = notifs.size();
                boolean visible = !notificationsLues && !notifs.isEmpty();
                notifBadgeLabel.setText(String.valueOf(notifs.size()));
                notifBadgeLabel.setVisible(visible);
                notifBadgeLabel.setManaged(visible);
            });
        }, "keneya-notif-sync");
        t.setDaemon(true);
        t.start();
    }

    public void mettreAJourNomUtilisateur(String nouveauNom) {
        if (nouveauNom == null || nouveauNom.trim().isEmpty()) return;
        String nom = nouveauNom.trim();
        sidebarUserLabel.setText(nom);
        userNameLabel.setText(nom);

        String clean = nom.replace("Dr.", "").trim();
        String[] parts = clean.split("\\s+");
        String init = parts.length >= 2
                ? ("" + parts[0].charAt(0) + parts[1].charAt(0)).toUpperCase()
                : clean.substring(0, Math.min(2, clean.length())).toUpperCase();
        sidebarAvatarLabel.setText(init);
        topAvatarLabel.setText(init);
    }

    private void construireMenuPatient() {
        menuContainer.getChildren().clear();
        menuButtons.clear();

        String libelleFamilleOuProfil = SessionManager.getIdFamille() > 0 ? "Ma Famille" : "Mon Profil Médical";
        ajouterItemMenu("Tableau de bord", "M3 3h7v7H3z M14 3h7v7h-7z M14 14h7v7h-7z M3 14h7v7H3z", "/fxml/patient_dashboard.fxml", 0);
        ajouterItemMenu("Rendez-vous", "M8 2v4 M16 2v4 M3 10h18 M5 4h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z", "/fxml/patient_rendezvous.fxml", 1);
        ajouterItemMenu(libelleFamilleOuProfil, "M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2 M9 7a4 4 0 1 0 0-8 4 4 0 0 0 0 8z M22 21v-2a4 4 0 0 0-3-3.87", "/fxml/patient_famille.fxml", 2);
        ajouterItemMenu("Dossiers médicaux", "M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z M14 2v6h6 M16 13H8 M16 17H8", "/fxml/patient_dossiers.fxml", 3);
        ajouterItemMenu("Carnets de vaccination", "M18 2l4 4 M17 7l3-3 M19 9L8.7 19.3c-1 1-2.5 1-3.4 0l-.6-.6c-1-1-1-2.5 0-3.4L15 5 M9 11l4 4", "/fxml/patient_vaccinations.fxml", 4);
        ajouterItemMenu("Mes Documents", "M22 19a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h5l2 3h9a2 2 0 0 1 2 2z", "/fxml/patient_documents.fxml", 5);
        ajouterItemMenu("Mes Factures", "M4 2v20l2-1 2 1 2-1 2 1 2-1 2 1 2-1 2 1V2l-2 1-2-1-2 1-2-1-2 1-2-1-2 1-2-1z M8 7h8 M8 11h8 M8 15h5", "/fxml/patient_factures.fxml", 6);
    }

    private void construireMenuMedecin() {
        menuContainer.getChildren().clear();
        menuButtons.clear();

        ajouterItemMenu("Tableau de bord", "M3 3h7v7H3z M14 3h7v7h-7z M14 14h7v7h-7z M3 14h7v7H3z", "/fxml/medecin_dashboard.fxml", 0);
        ajouterItemMenu("Mon Planning", "M8 2v4 M16 2v4 M3 10h18 M5 4h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z", "/fxml/medecin_planning.fxml", 1);
        ajouterItemMenu("Mes Consultations", "M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z M14 2v6h6 M16 13H8 M16 17H8", "/fxml/medecin_consultations.fxml", 2);
        ajouterItemMenu("Patients", "M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2 M9 7a4 4 0 1 0 0-8 4 4 0 0 0 0 8z M22 21v-2a4 4 0 0 0-3-3.87", "/fxml/medecin_patients.fxml", 3);
        ajouterItemMenu("Ordonnances", "M18 2l4 4 M17 7l3-3 M19 9L8.7 19.3c-1 1-2.5 1-3.4 0l-.6-.6c-1-1-1-2.5 0-3.4L15 5 M9 11l4 4", "/fxml/medecin_ordonnances.fxml", 4);
        ajouterItemMenu("Facturation", "M4 2v20l2-1 2 1 2-1 2 1 2-1 2 1 2-1 2 1V2l-2 1-2-1-2 1-2-1-2 1-2-1-2 1-2-1z M8 7h8 M8 11h8 M8 15h5", "/fxml/medecin_facturation.fxml", 5);
        ajouterItemMenu("Mon Profil", "M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2 M12 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8z", "/fxml/medecin_profil.fxml", 6);
    }

    private void construireMenuAdmin() {
        menuContainer.getChildren().clear();
        menuButtons.clear();

        ajouterItemMenu("Vue d'ensemble", "M3 3h7v7H3z M14 3h7v7h-7z M14 14h7v7h-7z M3 14h7v7H3z", "/fxml/admin_dashboard.fxml", 0);
        ajouterItemMenu("Validation médecins", "M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z M9 12l2 2 4-4", "/fxml/admin_validations.fxml", 1);
        ajouterItemMenu("Utilisateurs", "M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2 M9 7a4 4 0 1 0 0-8 4 4 0 0 0 0 8z M22 21v-2a4 4 0 0 0-3-3.87", "/fxml/admin_utilisateurs.fxml", 2);
        ajouterItemMenu("Référentiel médical", "M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z M14 2v6h6 M16 13H8 M16 17H8", "/fxml/admin_referentiel.fxml", 3);
        ajouterItemMenu("Cliniques", "M3 21h18 M5 21V7l8-4v18 M19 21V11l-6-4 M9 9v.01 M9 12v.01 M9 15v.01 M9 18v.01", "/fxml/admin_cliniques.fxml", 4);
        ajouterItemMenu("Historique", "M22 12h-4l-3 9L9 3l-3 9H2", "/fxml/admin_historique.fxml", 5);
        ajouterItemMenu("Paramètres", "M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6z M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 0 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 0 1-4 0v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 0 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 0 1 0-4h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 0 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 0 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 0 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9c.26.604.852.997 1.51 1H21a2 2 0 0 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z", "/fxml/admin_parametres.fxml", 6);
    }

    private void ajouterItemMenu(String titre, String svgData, String fxmlPath, int index) {
        SVGPath icon = new SVGPath();
        icon.setContent(svgData);
        icon.setFill(Color.TRANSPARENT);
        icon.setStroke(Color.web("#DBEAFE"));
        icon.setStrokeWidth(1.7);
        icon.setScaleX(0.75);
        icon.setScaleY(0.75);

        StackPane iconBox = new StackPane(icon);
        iconBox.setMinSize(20, 20);
        iconBox.setMaxSize(20, 20);

        Label lbl = new Label(titre);
        lbl.setStyle("-fx-text-fill: inherit; -fx-font-size: 13px; -fx-font-weight: inherit;");

        HBox graphic = new HBox(10, iconBox, lbl);
        graphic.setAlignment(Pos.CENTER_LEFT);

        Button btn = new Button();
        btn.setGraphic(graphic);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.getStyleClass().add("menu-btn");
        btn.setOnAction(e -> chargerVue(fxmlPath, titre, index));

        menuButtons.add(btn);
        menuContainer.getChildren().add(btn);
    }

    public void chargerVue(String fxmlPath, String titre, int activeIndex) {
        fermerPopupActif();
        this.currentFxmlPath = fxmlPath;
        this.currentPageTitle = titre;
        this.currentMenuIndex = activeIndex;
        pageTitleLabel.setText(titre);
        breadcrumbLabel.setText(espaceLabel + " / " + titre);

        for (int i = 0; i < menuButtons.size(); i++) {
            Button b = menuButtons.get(i);
            b.getStyleClass().removeAll("menu-btn", "menu-btn-actif");
            b.getStyleClass().add(i == activeIndex ? "menu-btn-actif" : "menu-btn");
        }

        try {
            URL resource = getClass().getResource(fxmlPath);
            if (resource != null) {
                Node vue = FXMLLoader.load(resource);
                contentArea.getChildren().setAll(vue);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        actualiserBadgeNotifications();
    }

    private void fermerPopupActif() {
        if (activePopup != null) {
            activePopup.hide();
            activePopup = null;
        }
    }

    @FXML
    private void handleNotifications(MouseEvent event) {
        if (activePopup != null && activePopup.isShowing()) {
            fermerPopupActif();
            return;
        }

        Popup popup = new Popup();
        popup.setAutoHide(true);

        VBox card = new VBox();
        card.setPrefWidth(340.0);
        card.setStyle("-fx-background-color: #FFFFFF; -fx-border-color: #E2E8F0; -fx-border-width: 1px; -fx-border-radius: 10px; -fx-background-radius: 10px;");
        card.setEffect(new DropShadow(18, 0, 6, Color.rgb(15, 23, 42, 0.14)));

        HBox header = new HBox();
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(14.0, 16.0, 12.0, 16.0));
        header.setStyle("-fx-border-color: transparent transparent #E2E8F0 transparent; -fx-border-width: 1px;");

        Label lblTitre = new Label("Notifications");
        lblTitre.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label btnFermer = new Label("Fermer");
        btnFermer.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748B; -fx-cursor: hand;");
        btnFermer.setOnMouseClicked(e -> popup.hide());
        header.getChildren().addAll(lblTitre, spacer, btnFermer);

        VBox listeNotifs = new VBox();
        List<NotificationItem> notifsBd = chargerNotificationsBd();
        if (notifsBd.isEmpty()) {
            Label lblVide = new Label("Aucune notification dans votre base de données.");
            lblVide.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748B; -fx-padding: 16px;");
            listeNotifs.getChildren().add(lblVide);
        } else {
            for (NotificationItem n : notifsBd) {
                listeNotifs.getChildren().add(
                        creerLigneNotification(
                                notificationsLues ? null : n.dotColorHex(),
                                n.titre(),
                                n.sousTitre(),
                                n.horodatage(),
                                () -> chargerVue(n.fxmlPath(), n.pageTitle(), n.menuIndex())
                        )
                );
            }
        }

        HBox footer = new HBox();
        footer.setAlignment(Pos.CENTER);
        footer.setPadding(new Insets(12.0, 16.0, 12.0, 16.0));
        Label btnToutLu = new Label("Marquer tout comme lu");
        btnToutLu.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #2563EB; -fx-cursor: hand;");
        btnToutLu.setOnMouseClicked(e -> {
            notificationsLues = true;
            notifBadgeLabel.setVisible(false);
            notifBadgeLabel.setManaged(false);
            popup.hide();
        });
        footer.getChildren().add(btnToutLu);

        card.getChildren().addAll(header, listeNotifs, footer);
        popup.getContent().add(card);

        Bounds bounds = notifButton.localToScreen(notifButton.getBoundsInLocal());
        popup.show(notifButton.getScene().getWindow(), bounds.getMaxX() - 340.0, bounds.getMaxY() + 8.0);
        activePopup = popup;
    }

    private HBox creerLigneNotification(String dotHexColor, String titre, String sousTitre, String horodatage, Runnable action) {
        HBox row = new HBox(10.0);
        row.setAlignment(Pos.TOP_LEFT);
        row.setPadding(new Insets(13.0, 16.0, 13.0, 16.0));
        String baseStyle = "-fx-background-color: #FFFFFF; -fx-border-color: transparent transparent #F1F5F9 transparent; -fx-border-width: 1px; -fx-cursor: hand;";
        String hoverStyle = "-fx-background-color: #F8FAFC; -fx-border-color: transparent transparent #F1F5F9 transparent; -fx-border-width: 1px; -fx-cursor: hand;";
        row.setStyle(baseStyle);

        StackPane dotContainer = new StackPane();
        dotContainer.setMinWidth(10.0);
        dotContainer.setMaxWidth(10.0);
        dotContainer.setPadding(new Insets(5.0, 0, 0, 0));

        Circle dot = new Circle(4.0);
        dot.setFill(dotHexColor != null ? Color.web(dotHexColor) : Color.TRANSPARENT);
        dotContainer.getChildren().add(dot);

        VBox textes = new VBox(3.0);
        HBox.setHgrow(textes, Priority.ALWAYS);
        Label lblTitre = new Label(titre);
        lblTitre.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");
        Label lblSousTitre = new Label(sousTitre);
        lblSousTitre.setStyle("-fx-font-size: 12px; -fx-text-fill: #475569;");
        Label lblTemps = new Label(horodatage);
        lblTemps.setStyle("-fx-font-size: 11px; -fx-text-fill: #94A3B8;");

        textes.getChildren().addAll(lblTitre, lblSousTitre, lblTemps);
        row.getChildren().addAll(dotContainer, textes);

        row.setOnMouseEntered(e -> row.setStyle(hoverStyle));
        row.setOnMouseExited(e -> row.setStyle(baseStyle));
        row.setOnMouseClicked(e -> {
            fermerPopupActif();
            if (action != null) action.run();
        });
        return row;
    }

    @FXML
    private void handleProfilMenu(MouseEvent event) {
        if (activePopup != null && activePopup.isShowing()) {
            fermerPopupActif();
            return;
        }

        Popup popup = new Popup();
        popup.setAutoHide(true);

        VBox card = new VBox();
        card.setPrefWidth(260.0);
        card.setStyle("-fx-background-color: #FFFFFF; -fx-border-color: #E2E8F0; -fx-border-width: 1px; -fx-border-radius: 10px; -fx-background-radius: 10px;");
        card.setEffect(new DropShadow(18, 0, 6, Color.rgb(15, 23, 42, 0.14)));

        HBox header = new HBox(12.0);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(14.0, 16.0, 14.0, 16.0));
        header.setStyle("-fx-border-color: transparent transparent #E2E8F0 transparent; -fx-border-width: 1px;");

        StackPane avatar = new StackPane();
        avatar.setMinSize(38.0, 38.0);
        avatar.setMaxSize(38.0, 38.0);
        avatar.setStyle("-fx-background-color: #DBEAFE; -fx-background-radius: 19px;");
        Label lblInit = new Label(topAvatarLabel.getText());
        lblInit.setStyle("-fx-text-fill: #1E3A8A; -fx-font-weight: bold; -fx-font-size: 13px;");
        avatar.getChildren().add(lblInit);

        VBox userInfos = new VBox(2.0);
        Label lblNom = new Label(userNameLabel.getText());
        lblNom.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");
        String subText = SessionManager.getSousTitreProfil();
        if (subText == null || subText.isBlank()) {
            subText = "ADMIN".equals(currentRole) ? "Administrateur · KENEYA"
                    : ("MEDECIN".equals(currentRole) ? "Médecin · KENEYA" : "Patient · KENEYA");
        }
        Label lblSub = new Label(subText);
        lblSub.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B;");
        userInfos.getChildren().addAll(lblNom, lblSub);
        header.getChildren().addAll(avatar, userInfos);

        VBox actionsList = new VBox(2.0);
        actionsList.setPadding(new Insets(6.0));

        if ("ADMIN".equals(currentRole)) {
            actionsList.getChildren().addAll(
                    creerLigneProfil("M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z M9 12l2 2 4-4",
                            "Validation médecins", "#1E293B", () -> chargerVue("/fxml/admin_validations.fxml", "Validation médecins", 1)),
                    creerLigneProfil("M22 12h-4l-3 9L9 3l-3 9H2",
                            "Journal d'activités", "#1E293B", () -> chargerVue("/fxml/admin_historique.fxml", "Historique", 5)),
                    creerLigneProfil("M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6z",
                            "Paramètres plateforme", "#1E293B", () -> chargerVue("/fxml/admin_parametres.fxml", "Paramètres", 6))
            );
        } else if ("MEDECIN".equals(currentRole)) {
            actionsList.getChildren().addAll(
                    creerLigneProfil("M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2 M12 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8z",
                            "Mon Profil", "#1E293B", () -> chargerVue("/fxml/medecin_profil.fxml", "Mon Profil", 6)),
                    creerLigneProfil("M8 2v4 M16 2v4 M3 10h18 M5 4h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z",
                            "Mon Planning", "#1E293B", () -> chargerVue("/fxml/medecin_planning.fxml", "Mon Planning", 1)),
                    creerLigneProfil("M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2 M9 7a4 4 0 1 0 0-8 4 4 0 0 0 0 8z",
                            "Mes Patients", "#1E293B", () -> chargerVue("/fxml/medecin_patients.fxml", "Patients", 3))
            );
        } else {
            actionsList.getChildren().addAll(
                    creerLigneProfil("M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2 M12 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8z",
                            "Mon profil", "#1E293B", () -> chargerVue("/fxml/patient_famille.fxml", "Ma Famille", 2)),
                    creerLigneProfil("M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z M14 2v6h6",
                            "Dossiers médicaux", "#1E293B", () -> chargerVue("/fxml/patient_dossiers.fxml", "Dossiers médicaux", 3)),
                    creerLigneProfil("M4 2v20l2-1 2 1 2-1 2 1 2-1 2 1 2-1 2 1V2l-2 1-2-1-2 1-2-1-2 1-2-1-2 1-2-1z",
                            "Mes factures", "#1E293B", () -> chargerVue("/fxml/patient_factures.fxml", "Mes Factures", 6))
            );
        }

        VBox footerBox = new VBox();
        footerBox.setPadding(new Insets(6.0));
        footerBox.setStyle("-fx-border-color: #E2E8F0 transparent transparent transparent; -fx-border-width: 1px;");
        footerBox.getChildren().add(creerLigneProfil(
                "M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4 M16 17l5-5-5-5 M21 12H9",
                "Déconnexion", "#DC2626", this::handleDeconnexion
        ));

        card.getChildren().addAll(header, actionsList, footerBox);
        popup.getContent().add(card);

        Bounds bounds = topProfilBox.localToScreen(topProfilBox.getBoundsInLocal());
        popup.show(topProfilBox.getScene().getWindow(), bounds.getMaxX() - 260.0, bounds.getMaxY() + 8.0);
        activePopup = popup;
    }

    private HBox creerLigneProfil(String svgData, String libelle, String textColorHex, Runnable action) {
        HBox row = new HBox(10.0);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(9.0, 12.0, 9.0, 12.0));
        String baseStyle = "-fx-background-color: transparent; -fx-background-radius: 6px; -fx-cursor: hand;";
        String hoverStyle = "-fx-background-color: #F1F5F9; -fx-background-radius: 6px; -fx-cursor: hand;";
        row.setStyle(baseStyle);

        SVGPath icon = new SVGPath();
        icon.setContent(svgData);
        icon.setFill(Color.TRANSPARENT);
        icon.setStroke(Color.web("#DC2626".equals(textColorHex) ? "#DC2626" : "#475569"));
        icon.setStrokeWidth(1.7);
        icon.setScaleX(0.72);
        icon.setScaleY(0.72);

        StackPane iconBox = new StackPane(icon);
        iconBox.setMinSize(18, 18);
        iconBox.setMaxSize(18, 18);

        Label lbl = new Label(libelle);
        lbl.setStyle("-fx-font-size: 13px; -fx-font-weight: " +
                ("#DC2626".equals(textColorHex) ? "bold" : "normal") +
                "; -fx-text-fill: " + textColorHex + ";");

        row.getChildren().addAll(iconBox, lbl);
        row.setOnMouseEntered(e -> row.setStyle(hoverStyle));
        row.setOnMouseExited(e -> row.setStyle(baseStyle));
        row.setOnMouseClicked(e -> {
            fermerPopupActif();
            if (action != null) action.run();
        });
        return row;
    }

    @FXML
    private void handleDeconnexion() {
        if (syncTimeline != null) {
            syncTimeline.stop();
        }
        fermerPopupActif();
        SessionManager.fermerSession();
        try {
            Parent root = FXMLLoader.load(getClass().getResource("/fxml/login.fxml"));
            Stage stage = (Stage) contentArea.getScene().getWindow();
            stage.setScene(new Scene(root, 1280, 680));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}