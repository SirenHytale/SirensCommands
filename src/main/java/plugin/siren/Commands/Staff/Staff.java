package plugin.siren.Commands.Staff;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;

/**
 * Who counts as staff, and how a message reaches them.
 *
 * <p>Membership is a permission rather than a configured list of names, so it
 * follows whatever ranks the server already has - and an owner who promotes
 * somebody does not have to remember to edit this mod too.</p>
 */
public final class Staff {

    /** Holding this makes a player staff for this mod's purposes. */
    public static final String PERMISSION = "sirenscommands.staff";

    private Staff(){
    }

    /**
     * @return every online staff member, in no particular order - the one
     *         display that wants them alphabetical ({@code /staff}) sorts its
     *         own copy, so the notify path does not pay for a sort it never
     *         shows.
     */
    @Nonnull
    public static List<PlayerRef> online(){
        List<PlayerRef> staff = new ArrayList<>();
        for(PlayerRef playerRef : Universe.get().getPlayers()){
            if(playerRef.hasPermission(PERMISSION)){
                staff.add(playerRef);
            }
        }
        return staff;
    }

    /**
     * Sends a line to every online staff member.
     *
     * @param message What to tell them.
     * @return how many were reached, so the sender can be told plainly when
     *         nobody is around.
     */
    public static int notify(@Nonnull Message message){
        int reached = 0;
        for(PlayerRef playerRef : online()){
            playerRef.sendMessage(message);
            reached++;
        }
        return reached;
    }
}
