import javax.swing.SwingUtilities;

import controller.ActivityController;
import controller.ReservationController;
import ui.GuestFrame;
import ui.ReceptionFrame;


public class Main {
	public static void main(String[] args) throws Exception {
		final ReservationController reservationController = new ReservationController ();
		final ActivityController activityController = new ActivityController();
		SwingUtilities.invokeLater(new Runnable() {
			@Override
			public void run() {
				ReceptionFrame receptionFrame = new ReceptionFrame(reservationController);
				receptionFrame.setVisible(true);
				GuestFrame guestFrame = new GuestFrame(activityController);
				guestFrame.setVisible(true);

			}
		});

	}
}
