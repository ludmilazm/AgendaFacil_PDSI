// HelloController.java
package org.example.agendafacil;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.VPos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField; // Importação adicionada
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;
import org.example.agendafacil.model.TarefaModel;

import java.io.IOException;
import java.sql.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HelloController {

    @FXML
    private GridPane gridHeader;

    @FXML
    private Button btnNovaTarefa;

    @FXML
    private TextField campoPesquisa;

    @FXML
    private Label labelPeriodo;

    @FXML
    private GridPane gridAgenda;


    private LocalDate dataInicialSemana;

    private final List<Label> labelsDias = new ArrayList<>();
    private final List<TarefaModel> tarefas = new ArrayList<>();

    @FXML
    public void initialize() {
        dataInicialSemana = LocalDate.now().with(DayOfWeek.MONDAY);
        atualizarCalendario();
        carregarTarefasDoBanco();
    }

    @FXML
    private void abrirNovaTarefa() {
        try {
            FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource("tarefa-form.fxml"));
            Parent root = fxmlLoader.load();

            TarefaController controller = fxmlLoader.getController();
            controller.setListaTarefas(tarefas);
            controller.setOnTarefaSalva(this::atualizarCalendario);

            Stage novaJanela = new Stage();
            novaJanela.setTitle("Nova Tarefa");
            novaJanela.setScene(new Scene(root));
            novaJanela.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void semanaAnterior() {
        dataInicialSemana = dataInicialSemana.minusWeeks(1);
        atualizarCalendario();
    }

    @FXML
    private void proximaSemana() {
        dataInicialSemana = dataInicialSemana.plusWeeks(1);
        atualizarCalendario();
    }

    private void atualizarCalendario() {
        atualizarTextoPeriodo();
        gridAgenda.getChildren().removeIf(node -> {
            Integer col = GridPane.getColumnIndex(node);
            return col != null && col > 0;
        });

        for (int linha = 0; linha <= 16; linha++) {
            for (int coluna = 1; coluna <= 7; coluna++) {
                Label target = new Label();
                target.setMinSize(100, 40);
                target.setStyle("-fx-border-color: transparent;");

                final int finalLinha = linha;
                final int finalColuna = coluna;

                target.setOnDragOver(event -> {
                    if (event.getGestureSource() != target && event.getDragboard().hasString()) {
                        event.acceptTransferModes(TransferMode.MOVE);
                    }
                    event.consume();
                });

                target.setOnDragDropped(event -> {
                    Dragboard db = event.getDragboard();
                    boolean success = false;
                    if (db.hasString()) {
                        int idTarefa = Integer.parseInt(db.getString());
                        String novaHora = String.format("%02d:00", finalLinha + 7);
                        LocalDate novaData = dataInicialSemana.plusDays(finalColuna - 1);
                        atualizarTarefaNoBanco(idTarefa, novaData.toString(), novaHora);
                        carregarTarefasDoBanco();
                        atualizarCalendario();
                        success = true;
                    }
                    event.setDropCompleted(success);
                    event.consume();
                });

                GridPane.setColumnIndex(target, coluna);
                GridPane.setRowIndex(target, linha);
                gridAgenda.getChildren().add(target);
            }
        }

        for (TarefaModel tarefaModel : tarefas) {
            try {
                LocalDate dataTarefa = LocalDate.parse(tarefaModel.getData());
                String horaTexto = tarefaModel.getHoraInicio();
                if (horaTexto == null || !horaTexto.matches("\\d{2}:\\d{2}")) {
                    System.out.println("Formato de hora inválido: " + horaTexto);
                    continue;
                }

                int hora = Integer.parseInt(horaTexto.split(":")[0]);
                int linha = hora - 7;

                if (linha < 0 || linha > 16) {
                    System.out.println("Hora fora do intervalo do calendário: " + horaTexto);
                    continue;
                }

                for (int i = 0; i < 7; i++) {
                    LocalDate diaColuna = dataInicialSemana.plusDays(i);
                    if (diaColuna.equals(dataTarefa)) {
                        int coluna = i + 1;
                        Label tarefa = new Label(tarefaModel.getTitulo());
                        String cor = tarefaModel.getCorCategoria();
                        if (cor == null || cor.isBlank()) {
                            cor = "#ff99cc";
                        }
                        tarefa.getStyleClass().add("label-tarefa");
                        tarefa.setStyle("-fx-background-color: " + cor + ";");
                        tarefa.setOnDragDetected(event -> {
                            Dragboard db = tarefa.startDragAndDrop(TransferMode.MOVE);
                            ClipboardContent content = new ClipboardContent();
                            content.putString(String.valueOf(tarefaModel.getIdTarefa()));
                            db.setContent(content);
                            db.setDragView(tarefa.snapshot(null, null));
                            event.consume();
                        });

                        GridPane.setColumnIndex(tarefa, coluna);
                        GridPane.setRowIndex(tarefa, linha);
                        gridAgenda.getChildren().add(tarefa);
                    }
                }
            } catch (Exception e) {
                System.out.println("Erro ao renderizar tarefa: " + tarefaModel.getTitulo());
                e.printStackTrace();
            }
        }

        for (int i = 0; i < 17; i++) {
            int hora = i + 7;
            String textoHora;
            if (hora < 12) {
                textoHora = hora + " AM";
            } else if (hora == 12) {
                textoHora = "12 PM";
            } else {
                textoHora = (hora - 12) + " PM";
            }
            Label horaLabel = new Label(textoHora);
            horaLabel.setStyle("-fx-text-fill: #444; -fx-font-size: 12px;");
            GridPane.setValignment(horaLabel, VPos.CENTER);
            GridPane.setRowIndex(horaLabel, i);
            GridPane.setColumnIndex(horaLabel, 0);
            gridAgenda.getChildren().add(horaLabel);
        }
    }

    void carregarTarefasDoBanco() {
        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:script/agenda.db")) {
            String sql = "SELECT " +
                    "t.idTarefa, t.titulo, t.descricao, t.data, t.horaInicio, t.horaFim, t.horaAlarme, t.status, " +
                    "c.cor AS corCategoria " +
                    "FROM tarefa t " +
                    "JOIN cria_categoria cc ON t.idTarefa = cc.fk_idTarefa " +
                    "JOIN categoria c ON cc.fk_idCategoria = c.idCategoria";
            try (PreparedStatement stmt = conn.prepareStatement(sql);
                 ResultSet rs = stmt.executeQuery()) {
                tarefas.clear();
                while (rs.next()) {
                    TarefaModel t = new TarefaModel();
                    t.setIdTarefa(rs.getInt("idTarefa"));
                    t.setTitulo(rs.getString("titulo"));
                    t.setDescricao(rs.getString("descricao"));
                    t.setData(rs.getString("data"));
                    t.setHoraInicio(rs.getString("horaInicio"));
                    t.setHoraFim(rs.getString("horaFim"));
                    t.setHoraAlarme(rs.getString("horaAlarme"));
                    t.setStatus(rs.getString("status"));
                    t.setCorCategoria(rs.getString("corCategoria"));
                    tarefas.add(t);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void realizarBusca() throws IOException {
        String termoBusca = campoPesquisa.getText();
        if (termoBusca != null && !termoBusca.isBlank()) {
            FXMLLoader fxmlLoader = new FXMLLoader(HelloApplication.class.getResource("busca.fxml"));
            Parent root = fxmlLoader.load();
            BuscaController buscaController = fxmlLoader.getController();
            // Passa o termo de busca para o controlador da nova janela
            buscaController.setTermoBusca(termoBusca);
            Stage stage = new Stage();
            stage.setTitle("Resultados da Busca");
            stage.setScene(new Scene(root));
            stage.show();
        }
    }

    private void atualizarTextoPeriodo() {
        LocalDate fimSemana = dataInicialSemana.plusDays(6);
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd MMM", new Locale("pt", "BR"));
        String texto = formatter.format(dataInicialSemana) + " - " + formatter.format(fimSemana);
        labelPeriodo.setText(texto);
    }

    public String calcularTextoPeriodo(LocalDate dataInicial) {
        LocalDate fimSemana = dataInicial.plusDays(6);
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd MMM", new Locale("pt", "BR"));
        return formatter.format(dataInicial) + " - " + formatter.format(fimSemana);
    }

    public List<TarefaModel> getTarefas() {
        return tarefas;
    }

    @FXML
    private void abrirTelaBusca() throws IOException {
        //Este método não será mais usado, pois a busca agora é realizada com o botão.
    }

    private void atualizarTarefaNoBanco(int idTarefa, String novaData, String novaHora) {
        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:script/agenda.db")) {
            String sql = "UPDATE tarefa SET data = ?, horaInicio = ? WHERE idTarefa = ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, novaData);
                stmt.setString(2, novaHora);
                stmt.setInt(3, idTarefa);
                stmt.executeUpdate();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}