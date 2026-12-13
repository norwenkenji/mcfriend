package net.donila.friend.skills;

import net.donila.friend.platform.Network;
import net.donila.friend.platform.Platform;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Навыки мира на выделенном сервере.
 *
 * <p>Навыки живут в {@link WorldSkills} сервера, а окна навыков читают {@link WorldSkills} своего
 * процесса. В одиночной игре это один и тот же объект; клиенту выделенного сервера сервер шлёт
 * снимок при входе и потом раз в секунду, если что-то поменялось. Правку в окне клиент отправляет
 * обратно целиком, а сервер берёт из неё только то, что окно вправе менять: взятые узлы и
 * потраченные очки. Очки он берёт по минимуму, так что правка не может их добавить.
 */
public final class СинхронНавыков {
    private static int тиков;
    private static CompoundTag послано;
    private static volatile boolean грязноКлиент;
    private static int клиентТиков;
    private static CompoundTag последнийСнимок;

    private СинхронНавыков() {
    }

    public static void register() {
        Platform.get().network().s2c(new Network.Type<>(СнимокНавыков.class, СнимокНавыков.ID, СнимокНавыков::read));
        Platform.get().network().c2s(new Network.Type<>(ПравкаНавыков.class, ПравкаНавыков.ID, ПравкаНавыков::read));

        Platform.get().network().onServer(ПравкаНавыков.class, (правка, context) -> context.execute(() -> {
            MinecraftServer сервер = context.server();
            if (сервер != null) {
                слить(правка.данные());
                разослать(сервер, true);
            }
        }));

        Platform.get().events().playerJoin((игрок, сервер) -> отправить(игрок));
        Platform.get().events().serverTickEnd(сервер -> {
            if (++тиков % 20 == 0) {
                разослать(сервер, false);
            }
        });
        Platform.get().events().serverStopped(сервер -> послано = null);
    }

    private static CompoundTag снимок() {
        return WorldSkills.get().save(new CompoundTag());
    }

    private static void отправить(ServerPlayer игрок) {
        if (Platform.get().canSend(игрок, СнимокНавыков.ID)) {
            Platform.get().sendToPlayer(игрок, new СнимокНавыков(снимок()));
        }
    }

    static void разослать(MinecraftServer сервер, boolean всегда) {
        CompoundTag т = снимок();
        if (!всегда && т.equals(послано)) {
            return;
        }

        послано = т;
        for (ServerPlayer игрок : сервер.getPlayerList().getPlayers()) {
            if (Platform.get().canSend(игрок, СнимокНавыков.ID)) {
                Platform.get().sendToPlayer(игрок, new СнимокНавыков(т));
            }
        }
    }

    static void слить(CompoundTag данные) {
        WorldSkills к = WorldSkills.load(данные);
        WorldSkills с = WorldSkills.get();
        с.открытые = к.открытые;
        с.очкиБоя = Math.min(с.очкиБоя, к.очкиБоя);
        с.очкиШахты = Math.min(с.очкиШахты, к.очкиШахты);
        с.очкиБориВзято = Math.max(с.очкиБориВзято, к.очкиБориВзято);
        с.очкиБориПоказано = Math.max(с.очкиБориПоказано, к.очкиБориПоказано);
        с.стенкиПоказаны = к.стенкиПоказаны;
        с.узлыПоказаны = к.узлыПоказаны;
        с.ступеньБояПоказана = к.ступеньБояПоказана;
        с.ступеньБориПоказана = к.ступеньБориПоказана;
        с.стенкиШахтыПоказаны = к.стенкиШахтыПоказаны;
        с.узлыШахтыПоказаны = к.узлыШахтыПоказаны;
        с.ступеньШахтыПоказана = к.ступеньШахтыПоказана;
        с.замокБояСломан |= к.замокБояСломан;
        с.киркаШахтыПоказана |= к.киркаШахтыПоказана;
        с.вместеВШахте = Math.max(с.вместеВШахте, к.вместеВШахте);
        с.рудыУчёбы = к.рудыУчёбы;
        с.первыйУголь |= к.первыйУголь;
        с.первоеЖелезо |= к.первоеЖелезо;
        с.первыйЛазурит |= к.первыйЛазурит;
        с.первыеРуды = к.первыеРуды;
        с.первоеКопаниеЖдёт = к.первоеКопаниеЖдёт;
        с.изменено();
    }

    /** Клиент: снимок с сервера. В одиночной игре окно и так видит навыки сервера, снимок не нужен. */
    public static void принять(CompoundTag данные) {
        if (!WorldSkills.клиентУдалённого()) {
            return;
        }

        WorldSkills старый = WorldSkills.get();
        WorldSkills н = WorldSkills.load(данные);
        н.окноШахтыОткрылосьМс = старый.окноШахтыОткрылосьМс;
        н.вернулсяВИгру = старый.вернулсяВИгру;
        н.первоеКопаниеЖдётСМс = старый.первоеКопаниеЖдётСМс;
        WorldSkills.подменить(н);
        последнийСнимок = данные;
        грязноКлиент = false;
    }

    /** Клиент вышел с сервера: навыки того мира больше не показываем. */
    public static void забыть() {
        if (!WorldSkills.клиентУдалённого()) {
            return;
        }

        WorldSkills.сбросКлиента();
        последнийСнимок = null;
        грязноКлиент = false;
    }

    static void клиентИзменил() {
        грязноКлиент = true;
    }

    public static boolean пораСлать() {
        if (!грязноКлиент) {
            return false;
        }

        if (++клиентТиков < 5) {
            return false;
        }

        клиентТиков = 0;
        return Platform.get().canSendToServer(ПравкаНавыков.ID);
    }

    public static void слатьСнимок() {
        грязноКлиент = false;
        CompoundTag т = WorldSkills.get().save(new CompoundTag());
        if (т.equals(последнийСнимок)) {
            return;
        }

        последнийСнимок = т;
        Platform.get().sendToServer(new ПравкаНавыков(т));
    }
}
