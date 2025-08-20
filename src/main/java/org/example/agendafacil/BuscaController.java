package org.example.agendafacil;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.AnchorPane;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javafx.fxml.FXML;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.Node;

public class BuscaController {
    @FXML
    private TextField campoPesquisa;

    @FXML
    private ListView<String> listaTarefasView;

    @FXML
    private AnchorPane painelLateral;

    @FXML
    private Label tituloTarefa;

    @FXML
    private Label horarioTarefa;

    @FXML
    private TextArea descricaoTarefa;

   private final ObservableList<String> todasTarefas = FXCollections.observableArrayList(
          //  "Reunião com equipe",
          //  "Comprar material de escritório",
          //  "Estudar JavaFX",
            //"Enviar relatório semanal"
    );

    private final ObservableList<String> tarefasFiltradas = FXCollections.observableArrayList();

    public void setTermoBusca(String termo) {
        if (campoPesquisa != null) {
            campoPesquisa.setText(termo);
            buscarTarefasPorTitulo(termo);
        }
    }
    @FXML
    public void initialize() {
        // Esta é a função que você chamava de 'busca()' antes.
        // Agora ela é a inicialização do controlador de busca.
        carregarTarefasDoBanco();
        tarefasFiltradas.setAll(todasTarefas);
        listaTarefasView.setItems(tarefasFiltradas);

        // Adiciona um listener para a barra de pesquisa
        campoPesquisa.textProperty().addListener((obs, oldText, newText) -> {
            buscarTarefasPorTitulo(newText);
        });

        listaTarefasView.setOnMouseClicked(event -> {
            String selecionada = listaTarefasView.getSelectionModel().getSelectedItem();
            if (selecionada != null) {
                mostrarDetalhesDaTarefa(selecionada); // novo método
            }
        });
    }

    @FXML
    private void fecharPainel() {
        painelLateral.setVisible(false);
        painelLateral.setManaged(false);
        painelLateral.setMouseTransparent(true);
    }

    @FXML
    public void buscarTarefa() {
        String textoBusca = campoPesquisa.getText();
        buscarTarefasPorTitulo(textoBusca);
    }

    private void buscarTarefasPorTitulo(String titulo) {
        if (titulo == null || titulo.isEmpty()) {
            tarefasFiltradas.setAll(todasTarefas);
        } else {
            tarefasFiltradas.setAll(
                    todasTarefas.filtered(t -> t.toLowerCase().contains(titulo.toLowerCase()))
            );
        }
    }

    public void mostrarTarefa(String titulo, String horario, String descricao) {
        tituloTarefa.setText(titulo);
        horarioTarefa.setText("Horário: " + horario);
        descricaoTarefa.setText(descricao);
        painelLateral.setVisible(true);
    }

    @FXML
    private void abrirTelaBusca() throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(HelloApplication.class.getResource("busca.fxml"));
        Parent root = fxmlLoader.load();

        Stage stage = new Stage();
        stage.setTitle("Busca de Tarefas");
        stage.setScene(new Scene(root));
        stage.show();
    }

    public void abrirFormularioTarefa(ActionEvent event) {
        System.out.println("Botão clicado - abrir formulário");
    }

    private Connection conectar() {
        try {
            String url = "jdbc:sqlite:script/agenda.db"; // ajuste o caminho se necessário
            return DriverManager.getConnection(url);
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    private void carregarTarefasDoBanco() {
        todasTarefas.clear();

        String sql = "SELECT titulo FROM tarefa"; // ou ajuste conforme a estrutura do seu banco

        try (Connection conn = conectar();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                String titulo = rs.getString("titulo");
                todasTarefas.add(titulo);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    private void mostrarDetalhesDaTarefa(String tituloTarefaSelecionada) {
        String sql = "SELECT * FROM tarefa WHERE titulo = ?";

        try (Connection conn = conectar();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, tituloTarefaSelecionada);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                String titulo = rs.getString("titulo");
                String descricao = rs.getString("descricao");
                String horaInicio = rs.getString("horaInicio");
                String horaFim = rs.getString("horaFim");

                mostrarTarefa(titulo, horaInicio + " - " + horaFim, descricao);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void voltarParaInicio(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("hello-view.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

}