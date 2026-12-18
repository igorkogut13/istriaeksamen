import javax.swing.SwingUtilities;

import controller.ActivityController;
import controller.ReservationController;
import ui.GuestFrame;
import ui.ReceptionFrame;


// Starter programmet og åbner de to vinduer: receptionen og gæstens aktivitetsbooking
public class Main {
	public static void main(String[] args) throws Exception {
		// Controllerne laves én gang og deles med vinduerne
		final ReservationController reservationController = new ReservationController ();
		final ActivityController activityController = new ActivityController();
		// Swing-vinduer skal laves på Swings egen tråd (Event Dispatch Thread)
		SwingUtilities.invokeLater(new Runnable() {
			@Override
			public void run() {
				// Vinduet til receptionen, hvor der oprettes reservationer
				ReceptionFrame receptionFrame = new ReceptionFrame(reservationController);
				receptionFrame.setVisible(true);
				// Vinduet til gæsten, hvor der bookes aktiviteter
				GuestFrame guestFrame = new GuestFrame(activityController);
				guestFrame.setVisible(true);

			}
		});

	}
}
