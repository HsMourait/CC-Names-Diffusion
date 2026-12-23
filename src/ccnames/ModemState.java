package ccnames;

import dan200.computercraft.shared.peripheral.modem.wired.CableModemVariant;

/** Shared by server scans, client labels and passive memory. */
final class ModemState {
    private ModemState() {}

    static boolean connected(CableModemVariant state) {
        // Early 1.20.1 builds have no isPeripheralOn(). The existing enum factory
        // encodes both independent flags: channel open, then peripheral enabled.
        var face = state.getFacing();
        return face != null && (state == CableModemVariant.from(face, false, true)
                             || state == CableModemVariant.from(face, true, true));
    }
}
