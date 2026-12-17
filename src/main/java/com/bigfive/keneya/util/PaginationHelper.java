package com.bigfive.keneya.util;

import javafx.collections.FXCollections;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;

import java.util.List;

public class PaginationHelper {

    public static <T> void paginer(TableView<T> table,
                                   List<T> tousLesElements,
                                   Label infoLabel,
                                   HBox boutonsBox,
                                   int taillePage,
                                   int pageDemande) {
        int total = (tousLesElements == null) ? 0 : tousLesElements.size();

        if (total == 0) {
            table.setItems(FXCollections.observableArrayList());
            table.refresh();
            ajusterHauteurTable(table, 1);
            if (infoLabel != null) {
                infoLabel.setText("Aucun élément à afficher");
            }
            if (boutonsBox != null) {
                boutonsBox.getChildren().clear();
            }
            return;
        }

        int totalPages = (int) Math.ceil((double) total / taillePage);
        int pageCourante = Math.max(1, Math.min(pageDemande, totalPages));

        int indexDebut = (pageCourante - 1) * taillePage;
        int indexFin = Math.min(indexDebut + taillePage, total);

        List<T> sousListe = tousLesElements.subList(indexDebut, indexFin);
        table.setItems(FXCollections.observableArrayList(sousListe));
        table.refresh();
        ajusterHauteurTable(table, sousListe.size());

        if (infoLabel != null) {
            infoLabel.setText("Affichage de " + (indexDebut + 1) + " à " + indexFin
                    + " sur " + total + " élément" + (total > 1 ? "s" : ""));
        }

        if (boutonsBox != null) {
            boutonsBox.getChildren().clear();

            Button btnPrev = new Button("‹");
            btnPrev.getStyleClass().add("bouton-secondaire");
            btnPrev.setDisable(pageCourante == 1);
            btnPrev.setOnAction(e -> paginer(table, tousLesElements, infoLabel, boutonsBox, taillePage, pageCourante - 1));
            boutonsBox.getChildren().add(btnPrev);

            for (int p = 1; p <= totalPages; p++) {
                final int cible = p;
                Button btnPage = new Button(String.valueOf(p));
                btnPage.getStyleClass().add(p == pageCourante ? "bouton-primaire" : "bouton-secondaire");
                btnPage.setOnAction(e -> paginer(table, tousLesElements, infoLabel, boutonsBox, taillePage, cible));
                boutonsBox.getChildren().add(btnPage);
            }

            Button btnNext = new Button("›");
            btnNext.getStyleClass().add("bouton-secondaire");
            btnNext.setDisable(pageCourante == totalPages);
            btnNext.setOnAction(e -> paginer(table, tousLesElements, infoLabel, boutonsBox, taillePage, pageCourante + 1));
            boutonsBox.getChildren().add(btnNext);
        }
    }

    private static void ajusterHauteurTable(TableView<?> table, int nbLignes) {
        double hauteur = 40.0 + (Math.max(nbLignes, 1) * 46.0);
        table.setPrefHeight(hauteur);
        table.setMinHeight(hauteur);
        table.setMaxHeight(hauteur);
    }
}