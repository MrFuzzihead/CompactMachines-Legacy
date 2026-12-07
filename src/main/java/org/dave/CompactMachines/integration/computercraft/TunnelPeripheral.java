package org.dave.CompactMachines.integration.computercraft;

import java.util.Set;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;

final class TunnelPeripheral implements IPeripheral {

    private final IPeripheral remote;

    TunnelPeripheral(IPeripheral remote) {
        this.remote = remote;
    }

    @Override
    public String getType() {
        return remote.getType();
    }

    @Override
    public String[] getMethodNames() {
        return remote.getMethodNames();
    }

    @Override
    public Object[] callMethod(IComputerAccess computer, ILuaContext context, int method, Object[] arguments)
        throws LuaException, InterruptedException {
        return remote.callMethod(computer, context, method, arguments);
    }

    @Override
    public void attach(IComputerAccess computer) {
        remote.attach(computer);
    }

    @Override
    public void detach(IComputerAccess computer) {
        remote.detach(computer);
    }

    @Override
    public boolean equals(IPeripheral other) {
        return other instanceof TunnelPeripheral ? remote.equals(((TunnelPeripheral) other).remote)
            : remote.equals(other);
    }

    @Override
    public Set<String> getAdditionalTypes() {
        return remote.getAdditionalTypes();
    }
}
