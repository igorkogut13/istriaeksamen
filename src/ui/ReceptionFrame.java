package ui;

import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.concurrent.ExecutionException;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;

import controller.ReservationController;
import model.Reservation;

// Vinduet hvor receptionen opretter en reservation
public class ReceptionFrame extends JFrame {

	private static final long serialVersionUID = 1L;
	private JPanel contentPane;
	// Felterne receptionen udfylder
	private JTextField guestIdField;
	private JTextField apartmentTypeIdField;
	private JTextField arrivalDateField;
	private JTextField nightsField;
	private JTextField discountField;
	private JButton createButton;
	// Vinduet kalder controlleren og kender ikke til databasen
	private ReservationController reservationController;

	// Bygger vinduet: en etiket og et tekstfelt pr. række
	public ReceptionFrame(ReservationController reservationController) {
		this.reservationController = reservationController;
		setTitle("Istria - Reception");
		// Lukkes receptionen, lukkes hele programmet
		setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		setBounds(100, 100, 576, 427);
		contentPane = new JPanel();
		contentPane.setBorder(new EmptyBorder(5, 5, 5, 5));
		setContentPane(contentPane);
		// 6 rækker og 2 kolonner: etiket til venstre, felt til højre
		contentPane.setLayout(new GridLayout(6, 2, 5, 5));

		// Gæstens id
		JLabel guestIdLabel = new JLabel("Guest id");
		guestIdLabel.setFont(new Font("Stencil", Font.PLAIN, 10));
		contentPane.add(guestIdLabel);

		guestIdField = new JTextField();
		guestIdField.setFont(new Font("Stencil", Font.PLAIN, 10));
		contentPane.add(guestIdField);
		guestIdField.setColumns(10);

		// Lejlighedstype
		JLabel apartmentTypeIdLabel = new JLabel("Apartment type id (1 = Family, 2 = Single)");
		apartmentTypeIdLabel.setFont(new Font("Stencil", Font.PLAIN, 10));
		contentPane.add(apartmentTypeIdLabel);

		apartmentTypeIdField = new JTextField();
		apartmentTypeIdField.setFont(new Font("Stencil", Font.PLAIN, 10));
		contentPane.add(apartmentTypeIdField);
		apartmentTypeIdField.setColumns(10);

		// Ankomstdato
		JLabel arrivalDateLabel = new JLabel("Arrival date (yyyy-mm-dd)");
		arrivalDateLabel.setFont(new Font("Stencil", Font.PLAIN, 10));
		contentPane.add(arrivalDateLabel);

		arrivalDateField = new JTextField();
		arrivalDateField.setFont(new Font("Stencil", Font.PLAIN, 10));
		// Forslag: i dag
		arrivalDateField.setText(LocalDate.now().toString());
		contentPane.add(arrivalDateField);
		arrivalDateField.setColumns(10);

		// Antal nætter
		JLabel nightsLabel = new JLabel("Number of nights");
		nightsLabel.setFont(new Font("Stencil", Font.PLAIN, 10));
		contentPane.add(nightsLabel);

		nightsField = new JTextField();
		nightsField.setFont(new Font("Stencil", Font.PLAIN, 10));
		contentPane.add(nightsField);
		nightsField.setColumns(10);

		// Individuel rabat i procent
		JLabel discountLabel = new JLabel("Individual discount % (0-100)");
		discountLabel.setFont(new Font("Stencil", Font.PLAIN, 10));
		contentPane.add(discountLabel);

		discountField = new JTextField();
		discountField.setFont(new Font("Stencil", Font.PLAIN, 10));
		// Forslag: ingen rabat
		discountField.setText("0");
		contentPane.add(discountField);
		discountField.setColumns(10);

		// Tom celle, så knappen kommer i højre kolonne
		contentPane.add(new JLabel(""));

		// Knappen der opretter reservationen
		createButton = new JButton("Create reservation");
		createButton.setFont(new Font("Stencil", Font.PLAIN, 10));
		createButton.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				onCreateReservationClicked();
			}
		});
		contentPane.add(createButton);
	}

	// Læser felterne, når der klikkes på knappen
	private void onCreateReservationClicked() {
		try {
			// trim() fjerner mellemrum før og efter
			int guestId = Integer.parseInt(guestIdField.getText().trim());
			int apartmentTypeId = Integer.parseInt(apartmentTypeIdField.getText().trim());
			LocalDate arrivalDate = LocalDate.parse(arrivalDateField.getText().trim());
			int nights = Integer.parseInt(nightsField.getText().trim());
			double discount = Double.parseDouble(discountField.getText().trim());
			createInBackground(guestId, apartmentTypeId, arrivalDate, nights, discount);
		} catch (NumberFormatException | DateTimeParseException e) {
			// Et tal eller en dato kunne ikke læses
			showWarning("Please check the fields. Numbers and a date like 2027-06-01 are required.");
		}
	}

	// Opretter reservationen i en baggrundstråd med SwingWorker, så vinduet ikke fryser
	private void createInBackground(int guestId, int apartmentTypeId, LocalDate arrivalDate, int nights,
			double discount) {
		// Knappen slås fra, så der ikke kan klikkes to gange
		createButton.setEnabled(false);
		SwingWorker<Reservation, Void> worker = new SwingWorker<Reservation, Void>() {
			// Kører i baggrundstråden
			protected Reservation doInBackground() throws Exception {
				return reservationController.createReservation(guestId, apartmentTypeId, arrivalDate, nights, discount);
			}

			// Kører på Swings tråd, når baggrundsarbejdet er færdigt
			protected void done() {
				createButton.setEnabled(true);
				try {
					// get() giver resultatet eller kaster den fejl, der skete i baggrunden
					showReservation(get());
				} catch (ExecutionException e) {
					// getCause() er den rigtige fejl, fx at der ikke er en ledig lejlighed
					showWarning(e.getCause().getMessage());
				} catch (InterruptedException e) {
					showWarning("The booking was interrupted.");
				}
			}
		};
		// Start baggrundstråden
		worker.execute();
	}

	// Viser reservationsnummer, lejlighed, pris og depositum
	private void showReservation(Reservation reservation) {
		String message = "Reservation " + reservation.getId() + " created."
				+ "\nApartment: " + reservation.getApartmentNumber()
				+ "\nPrice: " + reservation.getTotalPrice() + " EUR"
				+ "\nDeposit: " + reservation.getDeposit() + " EUR";
		JOptionPane.showMessageDialog(this, message, "Reservation created", JOptionPane.INFORMATION_MESSAGE);
	}

	// Viser en advarsel med grunden til, at reservationen ikke kunne oprettes
	private void showWarning(String message) {
		JOptionPane.showMessageDialog(this, message, "Reservation not created", JOptionPane.WARNING_MESSAGE);
	}
}
