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

import controller.ActivityController;
import model.ActivityBooking;

// Vinduet hvor gæsten booker en aktivitet
public class GuestFrame extends JFrame {

	private static final long serialVersionUID = 1L;
	private JPanel contentPane;
	// Felterne gæsten udfylder
	private JTextField apartmentNumberField;
	private JTextField facilityIdField;
	private JTextField courtIdField;
	private JTextField dateField;
	private JTextField startHourField;
	private JTextField instructorIdField;
	private JButton bookButton;
	// Vinduet kalder controlleren og kender ikke til databasen
	private ActivityController activityController;

	// Bygger vinduet: en etiket og et tekstfelt pr. række
	public GuestFrame(ActivityController activityController) {
		this.activityController = activityController;
		setTitle("Istria - Activities");
		// Lukker kun dette vindue, ikke hele programmet
		setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
		setBounds(700, 100, 700, 427);
		contentPane = new JPanel();
		contentPane.setBorder(new EmptyBorder(5, 5, 5, 5));
		setContentPane(contentPane);
		// 7 rækker og 2 kolonner: etiket til venstre, felt til højre
		contentPane.setLayout(new GridLayout(7, 2, 5, 5));

		// Lejlighedsnummer, fx F1
		JLabel apartmentNumberLabel = new JLabel("Apartment number");
		apartmentNumberLabel.setFont(new Font("Stencil", Font.PLAIN, 10));
		contentPane.add(apartmentNumberLabel);

		apartmentNumberField = new JTextField();
		apartmentNumberField.setFont(new Font("Stencil", Font.PLAIN, 10));
		contentPane.add(apartmentNumberField);
		apartmentNumberField.setColumns(10);

		// Facilitet. Etiketten viser, hvilket nummer der hører til hvilken sport
		JLabel facilityIdLabel = new JLabel("1 Tennis, 2 Fitness, 3 Badminton, 4 Volleyball, 5 Handball");
		facilityIdLabel.setFont(new Font("Stencil", Font.PLAIN, 10));
		contentPane.add(facilityIdLabel);

		facilityIdField = new JTextField();
		facilityIdField.setFont(new Font("Stencil", Font.PLAIN, 10));
		contentPane.add(facilityIdField);
		facilityIdField.setColumns(10);

		// Bane. Tom ved fitness
		JLabel courtIdLabel = new JLabel("Court id (empty for fitness)");
		courtIdLabel.setFont(new Font("Stencil", Font.PLAIN, 10));
		contentPane.add(courtIdLabel);

		courtIdField = new JTextField();
		courtIdField.setFont(new Font("Stencil", Font.PLAIN, 10));
		contentPane.add(courtIdField);
		courtIdField.setColumns(10);

		// Dato
		JLabel dateLabel = new JLabel("Date (yyyy-mm-dd)");
		dateLabel.setFont(new Font("Stencil", Font.PLAIN, 10));
		contentPane.add(dateLabel);

		dateField = new JTextField();
		dateField.setFont(new Font("Stencil", Font.PLAIN, 10));
		// Forslag: i morgen
		dateField.setText(LocalDate.now().plusDays(1).toString());
		contentPane.add(dateField);
		dateField.setColumns(10);

		// Starttime
		JLabel startHourLabel = new JLabel("Start hour (8-19)");
		startHourLabel.setFont(new Font("Stencil", Font.PLAIN, 10));
		contentPane.add(startHourLabel);

		startHourField = new JTextField();
		startHourField.setFont(new Font("Stencil", Font.PLAIN, 10));
		contentPane.add(startHourField);
		startHourField.setColumns(10);

		// Instruktør. Tom betyder ingen instruktør
		JLabel instructorIdLabel = new JLabel("Instructor id (empty = none)");
		instructorIdLabel.setFont(new Font("Stencil", Font.PLAIN, 10));
		contentPane.add(instructorIdLabel);

		instructorIdField = new JTextField();
		instructorIdField.setFont(new Font("Stencil", Font.PLAIN, 10));
		contentPane.add(instructorIdField);
		instructorIdField.setColumns(10);

		// Tom celle, så knappen kommer i højre kolonne
		contentPane.add(new JLabel(""));

		// Knappen der booker
		bookButton = new JButton("Book activity");
		bookButton.setFont(new Font("Stencil", Font.PLAIN, 10));
		bookButton.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				onBookActivityClicked();
			}
		});
		contentPane.add(bookButton);
	}

	// Læser felterne, når der klikkes på knappen
	private void onBookActivityClicked() {
		try {
			// trim() fjerner mellemrum før og efter
			String apartmentNumber = apartmentNumberField.getText().trim();
			int facilityId = Integer.parseInt(facilityIdField.getText().trim());
			Integer courtId = parseOptional(courtIdField.getText().trim());
			LocalDate date = LocalDate.parse(dateField.getText().trim());
			int startHour = Integer.parseInt(startHourField.getText().trim());
			Integer instructorId = parseOptional(instructorIdField.getText().trim());
			bookInBackground(apartmentNumber, facilityId, courtId, date, startHour, instructorId);
		} catch (NumberFormatException | DateTimeParseException e) {
			// Et tal eller en dato kunne ikke læses
			showWarning("Please check the fields. Numbers and a date like 2027-06-01 are required.");
		}
	}

	// Et tomt felt giver null, ellers tallet
	private Integer parseOptional(String text) {
		if (text.isEmpty()) {
			return null;
		}
		return Integer.valueOf(text);
	}

	// Booker i en baggrundstråd med SwingWorker, så vinduet ikke fryser, mens databasen arbejder
	private void bookInBackground(String apartmentNumber, int facilityId, Integer courtId, LocalDate date,
			int startHour, Integer instructorId) {
		// Knappen slås fra, så der ikke kan klikkes to gange
		bookButton.setEnabled(false);
		SwingWorker<ActivityBooking, Void> worker = new SwingWorker<ActivityBooking, Void>() {
			// Kører i baggrundstråden
			protected ActivityBooking doInBackground() throws Exception {
				return activityController.bookActivity(apartmentNumber, facilityId, courtId, date, startHour,
						instructorId);
			}

			// Kører på Swings tråd, når baggrundsarbejdet er færdigt
			protected void done() {
				bookButton.setEnabled(true);
				try {
					// get() giver resultatet eller kaster den fejl, der skete i baggrunden
					showBooking(get());
				} catch (ExecutionException e) {
					// getCause() er den rigtige fejl, fx at tiden er optaget
					showWarning(e.getCause().getMessage());
				} catch (InterruptedException e) {
					showWarning("The booking was interrupted.");
				}
			}
		};
		// Start baggrundstråden
		worker.execute();
	}

	// Viser at bookingen er gemt
	private void showBooking(ActivityBooking booking) {
		JOptionPane.showMessageDialog(this, "Booking " + booking.getId() + " created.", "Activity booked",
				JOptionPane.INFORMATION_MESSAGE);
	}

	// Viser en advarsel med grunden til, at bookingen ikke kunne laves
	private void showWarning(String message) {
		JOptionPane.showMessageDialog(this, message, "Activity not booked", JOptionPane.WARNING_MESSAGE);
	}
}
