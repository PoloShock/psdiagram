package cz.miroslavbartyzal.psdiagram.app.network;

import cz.miroslavbartyzal.psdiagram.app.global.I18n;
import java.util.Locale;

/**
 * The steps of a download and of the update that follows it, as the value of the property "status" that
 * {@link URLStringDownloader}, {@link URLFileDownloader} and the updater fire. The windows show {@link #text()}
 * and decide by the constant itself.
 */
public enum DownloadStatus
{
    CONNECTING,
    OPENING_STREAM,
    DOWNLOADING,
    DOWNLOADING_INFO,
    FINISHED,
    CANCELLED,
    VERIFYING_CHECKSUM,
    CHECKSUM_VERIFIED,
    EXTRACTING,
    PREPARING_INSTALL;

    /**
     * @return the text shown for this step
     */
    public String text()
    {
        return I18n.tr("download.status." + name().toLowerCase(Locale.ROOT));
    }

}
