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

public class GuestFrame extends JFrame {

	private static final long serialVersionUID = 1L;
	private JPanel contentPane;
	private JTextField apartmentNumberField;
	private JTextField facilityIdField;
	private JTextField courtIdField;
	private JTextField dateField;
	private JTextField startHourField;
	private JTextField instructorIdField;
	private JButton bookButton;
	private ActivityController activityController;

	public GuestFrame(ActivityController activityController) {
		this.activityController = activityController;
		setTitle("Istria - Activities");
		setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
		setBounds(700, 100, 700, 427);
		contentPane = new JPanel();
		contentPane.setBorder(new EmptyBorder(5, 5, 5, 5));
		setContentPane(contentPane);
		contentPane.setLayout(new GridLayout(7, 2, 5, 5));

		JLabel apartmentNumberLabel = new JLabel("Apartment number");
		apartmentNumberLabel.setFont(new Font("Stencil", Font.PLAIN, 10));
		contentPane.add(apartmentNumberLabel);

		apartmentNumberField = new JTextField();
		apartmentNumberField.setFont(new Font("Stencil", Font.PLAIN, 10));
		contentPane.add(apartmentNumberField);
		apartmentNumberField.setColumns(10);

		JLabel facilityIdLabel = new JLabel("1 Tennis, 2 Fitness, 3 Badminton, 4 Volleyball, 5 Handball");
		facilityIdLabel.setFont(new Font("Stencil", Font.PLAIN, 10));
		contentPane.add(facilityIdLabel);

		facilityIdField = new JTextField();
		facilityIdField.setFont(new Font("Stencil", Font.PLAIN, 10));
		contentPane.add(facilityIdField);
		facilityIdField.setColumns(10);

		JLabel courtIdLabel = new JLabel("Court id (empty for fitness)");
		courtIdLabel.setFont(new Font("Stencil", Font.PLAIN, 10));
		contentPane.add(courtIdLabel);

		courtIdField = new JTextField();
		courtIdField.setFont(new Font("Stencil", Font.PLAIN, 10));
		contentPane.add(courtIdField);
		courtIdField.setColumns(10);

		JLabel dateLabel = new JLabel("Date (yyyy-mm-dd)");
		dateLabel.setFont(new Font("Stencil", Font.PLAIN, 10));
		contentPane.add(dateLabel);

		dateField = new JTextField();
		dateField.setFont(new Font("Stencil", Font.PLAIN, 10));
		dateField.setText(LocalDate.now().plusDays(1).toString());
		contentPane.add(dateField);
		dateField.setColumns(10);

		JLabel startHourLabel = new JLabel("Start hour (8-19)");
		startHourLabel.setFont(new Font("Stencil", Font.PLAIN, 10));
		contentPane.add(startHourLabel);

		startHourField = new JTextField();
		startHourField.setFont(new Font("Stencil", Font.PLAIN, 10));
		contentPane.add(startHourField);
		startHourField.setColumns(10);

		JLabel instructorIdLabel = new JLabel("Instructor id (empty = none)");
		instructorIdLabel.setFont(new Font("Stencil", Font.PLAIN, 10));
		contentPane.add(instructorIdLabel);

		instructorIdField = new JTextField();
		instructorIdField.setFont(new Font("Stencil", Font.PLAIN, 10));
		contentPane.add(instructorIdField);
		instructorIdField.setColumns(10);

		contentPane.add(new JLabel(""));

		bookButton = new JButton("Book activity");
		bookButton.setFont(new Font("Stencil", Font.PLAIN, 10));
		bookButton.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				onBookActivityClicked();
			}
		});
		contentPane.add(bookButton);
	}

	private void onBookActivityClicked() {
		try {
			String apartmentNumber = apartmentNumberField.getText().trim();
			int facilityId = Integer.parseInt(facilityIdField.getText().trim());
			Integer courtId = parseOptional(courtIdField.getText().trim());
			LocalDate date = LocalDate.parse(dateField.getText().trim());
			int startHour = Integer.parseInt(startHourField.getText().trim());
			Integer instructorId = parseOptional(instructorIdField.getText().trim());
			bookInBackground(apartmentNumber, facilityId, courtId, date, startHour, instructorId);
		} catch (NumberFormatException | DateTimeParseException e) {
			showWarning("Please check the fields. Numbers and a date like 2027-06-01 are required.");
		}
	}

	private Integer parseOptional(String text) {
		if (text.isEmpty()) {
			return null;
		}
		return Integer.valueOf(text);
	}

	private void bookInBackground(String apartmentNumber, int facilityId, Integer courtId, LocalDate date,
			int startHour, Integer instructorId) {
		bookButton.setEnabled(false);
		SwingWorker<ActivityBooking, Void> worker = new SwingWorker<ActivityBooking, Void>() {
			protected ActivityBooking doInBackground() throws Exception {
				return activityController.bookActivity(apartmentNumber, facilityId, courtId, date, startHour,
						instructorId);
			}

			protected void done() {
				bookButton.setEnabled(true);
				try {
					showBooking(get());
				} catch (ExecutionException e) {
					showWarning(e.getCause().getMessage());
				} catch (InterruptedException e) {
					showWarning("The booking was interrupted.");
				}
			}
		};
		worker.execute();
	}

	private void showBooking(ActivityBooking booking) {
		JOptionPane.showMessageDialog(this, "Booking " + booking.getId() + " created.", "Activity booked",
				JOptionPane.INFORMATION_MESSAGE);
	}

	private void showWarning(String message) {
		JOptionPane.showMessageDialog(this, message, "Activity not booked", JOptionPane.WARNING_MESSAGE);
	}
}
