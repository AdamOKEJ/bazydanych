import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

import java.sql.*;

public class biblioteka extends JFrame {

    private static final String URL = "jdbc:mysql://localhost:3306/biblioteka";
    private static final String USER = "root";
    private static final String PASSWORD = "";


    private JTextField tfTytul, tfAutor, tfRok;
    private JTable tabela;
    private DefaultTableModel modelTabeli;
    private JButton btnDodaj, btnUsun, btnAktualizuj;

    public biblioteka() {
        setTitle("Księgozbiór - CRUD z MySQL");
        setSize(800, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));


        JPanel panelForm = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();


        gbc.gridx = 0; gbc.gridy = 0;
        panelForm.add(new JLabel("Tytuł:"), gbc);
        gbc.gridx = 1;
        tfTytul = new JTextField(20);
        panelForm.add(tfTytul, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        panelForm.add(new JLabel("Autor:"), gbc);
        gbc.gridx = 1;
        tfAutor = new JTextField(20);
        panelForm.add(tfAutor, gbc);

        gbc.gridx = 0; gbc.gridy = 2;
        panelForm.add(new JLabel("Rok wydania:"), gbc);
        gbc.gridx = 1;
        tfRok = new JTextField(20);
        panelForm.add(tfRok, gbc);


        JPanel panelPrzyciskow = new JPanel(new FlowLayout());
        btnDodaj = new JButton("Dodaj");
        btnAktualizuj = new JButton("Aktualizuj");
        btnUsun = new JButton("Usuń wybranego");

        panelPrzyciskow.add(btnDodaj);
        panelPrzyciskow.add(btnAktualizuj);
        panelPrzyciskow.add(btnUsun);

        gbc.gridx = 0; gbc.gridy = 3;
        gbc.gridwidth = 2;
        panelForm.add(panelPrzyciskow, gbc);

        add(panelForm, BorderLayout.NORTH);


        String[] kolumny = {"ID", "Tytuł", "Autor", "Rok wydania"};
        modelTabeli = new DefaultTableModel(kolumny, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tabela = new JTable(modelTabeli);
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(new JScrollPane(tabela), BorderLayout.CENTER);


        btnDodaj.addActionListener(e -> dodajKsiazke());
        btnUsun.addActionListener(e -> usunKsiazke());
        btnAktualizuj.addActionListener(e -> aktualizujKsiazke());


        tabela.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                wypelnijPolaZaznaczonegoWiersza();
            }
        });


        odswiezTabele();
    }

    private Connection polacz() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    private void odswiezTabele() {
        modelTabeli.setRowCount(0); // wyczyść
        String sql = "SELECT id, tytul, autor, rok_wydania FROM ksiazki ORDER BY id";

        try (Connection conn = polacz();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                int id = rs.getInt("id");
                String tytul = rs.getString("tytul");
                String autor = rs.getString("autor");
                Integer rok = rs.getInt("rok_wydania");
                String rokStr = (rok == 0) ? "" : rok.toString();

                modelTabeli.addRow(new Object[]{id, tytul, autor, rokStr});
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Błąd odczytu danych: " + ex.getMessage(),
                    "Błąd", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void dodajKsiazke() {
        String tytul = tfTytul.getText().trim();
        String autor = tfAutor.getText().trim();
        String rokStr = tfRok.getText().trim();

        if (tytul.isEmpty() || autor.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Tytuł i autor są wymagane!", "Błąd", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String sql = "INSERT INTO ksiazki (tytul, autor, rok_wydania) VALUES (?, ?, ?)";
        try (Connection conn = polacz();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, tytul);
            pstmt.setString(2, autor);
            if (rokStr.isEmpty()) {
                pstmt.setNull(3, Types.INTEGER);
            } else {
                pstmt.setInt(3, Integer.parseInt(rokStr));
            }

            pstmt.executeUpdate();
            JOptionPane.showMessageDialog(this, "Książka dodana!");
            wyczyscPola();
            odswiezTabele();

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Rok musi być liczbą!", "Błąd", JOptionPane.ERROR_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Błąd dodawania: " + ex.getMessage(),
                    "Błąd", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void usunKsiazke() {
        int wybranyWiersz = tabela.getSelectedRow();
        if (wybranyWiersz == -1) {
            JOptionPane.showMessageDialog(this, "Zaznacz książkę do usunięcia!", "Uwaga", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int id = (int) modelTabeli.getValueAt(wybranyWiersz, 0);

        int potwierdzenie = JOptionPane.showConfirmDialog(this,
                "Czy na pewno usunąć książkę o ID = " + id + "?", "Potwierdź usunięcie",
                JOptionPane.YES_NO_OPTION);

        if (potwierdzenie == JOptionPane.YES_OPTION) {
            String sql = "DELETE FROM ksiazki WHERE id = ?";
            try (Connection conn = polacz();
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {

                pstmt.setInt(1, id);
                pstmt.executeUpdate();
                JOptionPane.showMessageDialog(this, "Książka usunięta!");
                odswiezTabele();
                wyczyscPola();

            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Błąd usuwania: " + ex.getMessage(),
                        "Błąd", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void aktualizujKsiazke() {
        int wybranyWiersz = tabela.getSelectedRow();
        if (wybranyWiersz == -1) {
            JOptionPane.showMessageDialog(this, "Zaznacz książkę do aktualizacji!", "Uwaga", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int id = (int) modelTabeli.getValueAt(wybranyWiersz, 0);
        String tytul = tfTytul.getText().trim();
        String autor = tfAutor.getText().trim();
        String rokStr = tfRok.getText().trim();

        if (tytul.isEmpty() || autor.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Tytuł i autor są wymagane!", "Błąd", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String sql = "UPDATE ksiazki SET tytul = ?, autor = ?, rok_wydania = ? WHERE id = ?";
        try (Connection conn = polacz();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, tytul);
            pstmt.setString(2, autor);
            if (rokStr.isEmpty()) {
                pstmt.setNull(3, Types.INTEGER);
            } else {
                pstmt.setInt(3, Integer.parseInt(rokStr));
            }
            pstmt.setInt(4, id);

            int zmienione = pstmt.executeUpdate();
            if (zmienione > 0) {
                JOptionPane.showMessageDialog(this, "Książka zaktualizowana!");
                odswiezTabele();
            }

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Rok musi być liczbą!", "Błąd", JOptionPane.ERROR_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Błąd aktualizacji: " + ex.getMessage(),
                    "Błąd", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void wyczyscPola() {
        tfTytul.setText("");
        tfAutor.setText("");
        tfRok.setText("");
    }

    private void wypelnijPolaZaznaczonegoWiersza() {
        int wiersz = tabela.getSelectedRow();
        if (wiersz != -1) {
            tfTytul.setText(modelTabeli.getValueAt(wiersz, 1).toString());
            tfAutor.setText(modelTabeli.getValueAt(wiersz, 2).toString());
            Object rok = modelTabeli.getValueAt(wiersz, 3);
            tfRok.setText(rok == null ? "" : rok.toString());
        }
    }

    public static void main(String[] args) {



        SwingUtilities.invokeLater(() -> {
            new biblioteka().setVisible(true);
        });
    }
}