package pl.pabilo8.immersiveintelligence.common.util.diplomacy;

import pl.pabilo8.immersiveintelligence.common.util.ISerializableEnum;

/**
 * Selects the wording of a diplomatic event for the receiving faction.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 30.12.2026
 */
enum FactionAnnouncement implements ISerializableEnum
{
	CLAIMED,
	CONQUERED,
	LOST,
	ENEMY,
	NEUTRAL,
	ALLIED,
	DISPUTE,
	ACCEPTED,
	REJECTED,
	CONCEDED,
	DEFIED,
	ULTIMATUM_WAR;

	String key(LawForm audience, LawForm other)
	{
		String key = getName();
		if(audience==LawForm.DEFAULT)
			return key;
		key += "."+audience.getName();
		if((this==LOST||this==CONQUERED||this==ENEMY)&&opposed(audience, other))
			key += "."+other.getName();
		return key;
	}

	private static boolean opposed(LawForm audience, LawForm other)
	{
		switch(audience)
		{
			case COMMUNE:
				return other==LawForm.COMMISARIAT;
			case COMMISARIAT:
				return other==LawForm.COMMUNE;
			case REPUBLIC:
				return other==LawForm.DYNASTY;
			case DYNASTY:
				return other==LawForm.REPUBLIC;
			case COMPANY:
				return other==LawForm.FREE_CITY;
			case FREE_CITY:
				return other==LawForm.COMPANY;
			default:
				return false;
		}
	}
}
