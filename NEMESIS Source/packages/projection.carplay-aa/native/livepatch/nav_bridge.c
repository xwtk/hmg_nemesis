/* Translate GAL NavigationState (0x8006) and NavigationCurrentPosition (0x8007)
 * into the legacy next-turn and distance callbacks. routeMessage in
 * libautoreceiver_infobank.so rejects both ids before Java runs.
 *
 * The callbacks are the existing C++ trampolines. The string object they
 * read is the small-buffer layout used by the next-turn handler: data
 * pointer at byte 20, end pointer at byte 16, and a short string stored
 * in the object itself when the pointer at +20 still equals the object.
 */

#include <stdint.h>

#define MSG_STATE 0x8006
#define MSG_POSITION 0x8007
#define CB_OFF 0x2c
#define TEXT_MAX 96

#define EV_STRAIGHT 14
#define SIDE_LEFT 1
#define SIDE_RIGHT 2
#define SIDE_UNSPEC 3

typedef void (*turn_fn)(void *self, void *road, int side, int event,
			void *image, int angle, int number);
typedef void (*dist_fn)(void *self, int meters, int seconds, int display_e3,
			int units);
typedef void (*str_init_fn)(void *obj, const char *begin, const char *end);
typedef void (*str_fini_fn)(void *obj);

typedef struct {
	int has_turn;
	int event;
	int side;
	int angle;
	int number;
	const uint8_t *text;
	unsigned text_len;
	int has_dist;
	int meters;
	int units;
	int display_e3;
	/* Trip remaining, from NavigationCurrentPosition.destination_distances.
	 * trip_meters and trip_seconds are -1 when that half is absent. */
	int has_trip;
	int trip_meters;
	int trip_seconds;
	int trip_units;
	/* Place name from Destination.title / address. Not the maneuver cue. */
	const uint8_t *dest_name;
	unsigned dest_name_len;
	/* 0 = one destination (finish flag). 1 = a stop remains after this one. */
	int has_est;
	int est_point;
	/* destinations[0] has the charger field 2 with power > CHARGER_MIN_W. */
	int charger;
	/* Distance attached to this step. Later steps are listed only when set. */
	int step_has_dist;
	int step_meters;
	int step_units;
	int step_e3;
	int saw_steps;
	int lane_n;
	uint8_t lane_mark[8];
	uint8_t lane_icon[8][3];
	int preview_n;
	struct {
		int event;
		int side;
		int angle;
		int number;
		int meters;
		int units;
		int display_e3;
		const uint8_t *text;
		unsigned text_len;
	} preview[3];
} NavOut;

/* Java onNextTurn treats this event as a destination-name update and
 * does not touch the current arrow. number is the finish/via flag, or -1. */
#define DEST_NAME_EVENT 32
/* Events 64..66 are the following maneuvers that carried a distance.
 * 67 closes that list. The maneuver event is packed into number. */
#define PREVIEW_EVENT 64
#define PREVIEW_END 67
/* Java onNextTurn treats this as the current junction's lanes. The road
 * string is hex: lane count, then mark and three arrow bytes per lane. */
#define LANE_EVENT 34
/* Trip units: low 8 are the distance unit, 0x100 marks a trip,
 * 0x800 means est_point is valid, est_point sits at bit 12.
 * Preview distances use 0x200 and the slot at bit 10. */
#define TRIP_BIT 0x100
#define PREVIEW_BIT 0x200
#define EST_BIT 0x800
/* The next stop is a DC fast charger (power > CHARGER_MIN_W). Bit 16, not 14:
 * GpmNaviTBTManager.onTrip reads est_point as (units >> 12) & 0xf, which is bits
 * 12..15, and the distance unit as units & 0xff. Nothing reads above bit 15. */
#define CHARGER_BIT 0x10000
#define CHARGER_MIN_W 50000
typedef int nav_charger_bit_is_clear[((CHARGER_BIT & (0xff | TRIP_BIT | PREVIEW_BIT |
	(3 << 10) | EST_BIT | (0xf << 12))) == 0) ? 1 : -1];

/* side in the top 3 bits, legacy NextTurnEnum in the low 5.
 * DEPART becomes STRAIGHT so the cluster draws arrow 0x41. DESTINATION
 * stays DESTINATION: ahead is 0x70, right 0x71, left 0x72. A fork stays
 * FORK so the cluster draws the curved continue. ROUNDABOUT_ENTER and
 * ROUNDABOUT_EXIT become ENTER_AND_EXIT because GPM drops ENTER and the
 * exit case ignores the angle. FERRY_TRAIN becomes FERRY_BOAT because
 * GPM drops FERRY_TRAIN. */
static const uint8_t k_map[43] = {
	96,			/* UNKNOWN */
	110,			/* DEPART -> straight */
	98,			/* NAME_CHANGE */
	35,  67,		/* KEEP left, right -> slight */
	35,  67,		/* slight left, right */
	36,  68,		/* turn left, right */
	37,  69,		/* sharp left, right */
	38,  70,		/* u-turn left, right */
	35,  67,  39,  71,	/* on-ramp slight -> slight; normal stays on-ramp */
	39,  71,  39,  71,	/* on-ramp sharp, u-turn */
	35,  67,  40,  72,	/* off-ramp slight -> slight; normal stays off-ramp */
	41,  73,		/* fork left, right */
	42,  74,  106,		/* merge left, right, unspecified */
	109,			/* roundabout enter -> enter-and-exit */
	77,			/* roundabout exit -> enter-and-exit, side right */
	77,  77,		/* enter-and-exit clockwise */
	45,  45,		/* enter-and-exit counter-clockwise */
	110,			/* STRAIGHT */
	112,  112,		/* ferry boat, ferry train */
	115, 115,		/* destination, destination straight */
	51,  83			/* destination left, right */
};

typedef int nav_map_is_43[(sizeof k_map == 43) ? 1 : -1];

static int pb_varint(const uint8_t **pp, const uint8_t *end, unsigned *out)
{
	const uint8_t *p = *pp;
	unsigned v = 0;
	int shift = 0;
	int i;

	for (i = 0; i < 10; i++) {
		unsigned c;

		if (p >= end)
			return 0;
		c = *p++;
		if (shift < 32)
			v |= (c & 0x7fu) << shift;
		if ((c & 0x80u) == 0) {
			*pp = p;
			*out = v;
			return 1;
		}
		shift += 7;
	}
	return 0;
}

static int pb_skip(const uint8_t **pp, const uint8_t *end, unsigned wire)
{
	unsigned n;
	const uint8_t *p = *pp;

	if (wire == 0)
		return pb_varint(pp, end, &n);
	if (wire == 1) {
		if ((unsigned)(end - p) < 8)
			return 0;
		*pp = p + 8;
		return 1;
	}
	if (wire == 5) {
		if ((unsigned)(end - p) < 4)
			return 0;
		*pp = p + 4;
		return 1;
	}
	if (wire != 2)
		return 0;
	if (!pb_varint(&p, end, &n) || n > (unsigned)(end - p))
		return 0;
	*pp = p + n;
	return 1;
}

/* First length-delimited field. Returns 0, or -1 if the message is truncated. */
static int pb_bytes(const uint8_t *p, const uint8_t *end, unsigned field,
		    const uint8_t **sp, const uint8_t **se, int *found)
{
	*found = 0;
	while (p < end) {
		unsigned key, tag, wire, n;

		if (!pb_varint(&p, end, &key))
			return -1;
		tag = key >> 3;
		wire = key & 7;
		if (tag == 0 || tag > 64)
			return -1;
		if (wire == 2) {
			if (!pb_varint(&p, end, &n) || n > (unsigned)(end - p))
				return -1;
			if (tag == field && !*found) {
				*sp = p;
				*se = p + n;
				*found = 1;
			}
			p += n;
			continue;
		}
		if (!pb_skip(&p, end, wire))
			return -1;
	}
	return 0;
}

static int pb_u32(const uint8_t *p, const uint8_t *end, unsigned field,
		  unsigned *val, int *found)
{
	*found = 0;
	while (p < end) {
		unsigned key, tag, wire, n;

		if (!pb_varint(&p, end, &key))
			return -1;
		tag = key >> 3;
		wire = key & 7;
		if (tag == 0 || tag > 64)
			return -1;
		if (wire == 0) {
			if (!pb_varint(&p, end, &n))
				return -1;
			if (tag == field && !*found) {
				*val = n;
				*found = 1;
			}
			continue;
		}
		if (!pb_skip(&p, end, wire))
			return -1;
	}
	return 0;
}

/* Next length-delimited field with this tag. 1 found, 0 none, -1 truncated. */
static int pb_next_bytes(const uint8_t **pp, const uint8_t *end, unsigned field,
			 const uint8_t **sp, const uint8_t **se)
{
	const uint8_t *p = *pp;

	while (p < end) {
		unsigned key, tag, wire, n;

		if (!pb_varint(&p, end, &key))
			return -1;
		tag = key >> 3;
		wire = key & 7;
		if (tag == 0 || tag > 64)
			return -1;
		if (wire == 2) {
			if (!pb_varint(&p, end, &n) || n > (unsigned)(end - p))
				return -1;
			if (tag == field) {
				*sp = p;
				*se = p + n;
				*pp = p + n;
				return 1;
			}
			p += n;
			continue;
		}
		if (!pb_skip(&p, end, wire))
			return -1;
	}
	*pp = p;
	return 0;
}

static unsigned trim_text(const uint8_t *s, unsigned n)
{
	/* Only a cut can split a character; back up while the first dropped byte continues one (#125). */
	if (n <= TEXT_MAX)
		return n;
	n = TEXT_MAX;
	while (n > 0 && (s[n] & 0xc0) == 0x80)
		n--;
	return n;
}

static int text_name(const uint8_t *s, unsigned n)
{
	unsigned i;

	if (n < 1 || n > TEXT_MAX)
		return 0;
	for (i = 0; i < n; i++) {
		if (s[i] < 0x20)
			return 0;
	}
	return 1;
}

static int prefix_eq(const uint8_t *s, unsigned n, const char *lit)
{
	unsigned i;

	for (i = 0; lit[i]; i++) {
		unsigned c;

		if (i >= n)
			return 0;
		c = s[i];
		if (c >= 'A' && c <= 'Z')
			c = c + ('a' - 'A');
		if (c != (unsigned char)lit[i])
			return 0;
	}
	return 1;
}

static int parse_nav_distance(const uint8_t *p, const uint8_t *end,
			      unsigned *meters, unsigned *units, int *shown_e3);
static int explicit_distance(const uint8_t *p, const uint8_t *end,
			     unsigned *meters, unsigned *units, int *shown_e3);

static int parse_step(const uint8_t *p, const uint8_t *end, NavOut *o)
{
	const uint8_t *sub, *sube, *cue, *cuee;
	unsigned type = 0, exitn = 0, angle = 0;
	int found = 0, have_type = 0, have_exit = 0, have_angle = 0, car = 0;
	unsigned packed;

	o->step_has_dist = 0;
	o->step_meters = 0;
	o->step_units = 1;
	o->step_e3 = -1;
	if (pb_bytes(p, end, 1, &sub, &sube, &found) < 0)
		return -1;
	if (found) {
		if (pb_u32(sub, sube, 1, &type, &have_type) < 0)
			return -1;
		if (pb_u32(sub, sube, 2, &exitn, &have_exit) < 0)
			return -1;
		if (pb_u32(sub, sube, 3, &angle, &have_angle) < 0)
			return -1;
		/* A display string means this is a Distance, not a maneuver. */
		{
			const uint8_t *ds, *dse;
			int hd = 0;

			if (pb_bytes(sub, sube, 2, &ds, &dse, &hd) == 0 && hd) {
				type = 1000;
				have_type = 1;
				car = 1;
			}
		}
	}
	o->text = 0;
	o->text_len = 0;
	found = 0;
	if (pb_bytes(p, end, 4, &cue, &cuee, &found) < 0)
		return -1;
	if (found) {
		int cue_found = 0;

		if (pb_bytes(cue, cuee, 1, &sub, &sube, &cue_found) < 0)
			return -1;
		if (cue_found && sube > sub) {
			o->text = sub;
			o->text_len = trim_text(sub, (unsigned)(sube - sub));
		}
	}
	if (o->text_len == 0) {
		found = 0;
		if (pb_bytes(p, end, 2, &cue, &cuee, &found) < 0)
			return -1;
		if (found) {
			int road_found = 0;

			if (pb_bytes(cue, cuee, 1, &sub, &sube, &road_found) < 0)
				return -1;
			if (road_found && sube > sub) {
				o->text = sub;
				o->text_len = trim_text(sub, (unsigned)(sube - sub));
			}
		}
	}
	/* Car NavigationState.Step puts Distance at field 1 and Maneuver at
	 * field 2. A metre count is not a maneuver type. */
	if (have_type && type >= 43) {
		const uint8_t *man, *mane;
		unsigned t2 = 0;
		int ht2 = 0, manf = 0;

		if (pb_bytes(p, end, 2, &man, &mane, &manf) == 0 && manf &&
		    pb_u32(man, mane, 1, &t2, &ht2) == 0 && ht2 && t2 < 57) {
			type = t2;
			car = 1;
			have_exit = 0;
			have_angle = 0;
			if (pb_u32(man, mane, 2, &exitn, &have_exit) < 0)
				return -1;
			if (pb_u32(man, mane, 3, &angle, &have_angle) < 0)
				return -1;
		}
		have_type = 1;
	}
	/* Cue on the car Step is field 5: elements.text, else alternate_text. */
	if (o->text_len == 0) {
		found = 0;
		if (pb_bytes(p, end, 5, &cue, &cuee, &found) == 0 && found) {
			int cue_found = 0;
			const uint8_t *el, *ele;

			if (pb_bytes(cue, cuee, 1, &el, &ele, &cue_found) == 0 &&
			    cue_found) {
				int tf = 0;

				if (pb_bytes(el, ele, 1, &sub, &sube, &tf) == 0 &&
				    tf && sube > sub) {
					o->text = sub;
					o->text_len = trim_text(sub,
						(unsigned)(sube - sub));
				}
			}
			if (o->text_len == 0) {
				cue_found = 0;
				if (pb_bytes(cue, cuee, 2, &sub, &sube,
					     &cue_found) == 0 &&
				    cue_found && sube > sub &&
				    text_name(sub, (unsigned)(sube - sub))) {
					o->text = sub;
					o->text_len = trim_text(sub,
						(unsigned)(sube - sub));
				}
			}
		}
	}
	if (!have_type && o->text_len == 0) {
		o->has_turn = 0;
		return 0;
	}
	if (!have_type)
		type = 0;
	/* GAL ManeuverType past 42: roundabout enter/exit without the
	 * exit count, then ferry with a side. */
	if (!car && type >= 43) {
		if (type == 43 || type == 45)
			type = 30;
		else if (type == 44 || type == 46)
			type = 31;
		else if (type >= 47 && type <= 50)
			type = 37;
		else
			type = 0;
	}
	/* Car Maneuver.Type past the dense 0..42 prefix. */
	if (type >= 43) {
		if (type == 47)
			type = 36;
		else if (type == 48)
			type = 37;
		else if (type == 49)
			type = 38;
		else if (type == 50 || type == 51)
			type = 39;
		else if (type == 52)
			type = 41;
		else if (type == 53)
			type = 42;
		else if (type == 54)
			type = 29;
		else if (type == 55)
			type = 32;
		else if (type == 56)
			type = 34;
		else
			type = 0;
	}
	packed = k_map[type];
	o->event = (int)(packed & 31);
	o->side = (int)(packed >> 5);
	/* English Maps cues. A lean whose type number missed the table still
	 * has to be a slight turn, not a full turn or a straight line. */
	if (o->text && (prefix_eq(o->text, o->text_len, "slight left") ||
			prefix_eq(o->text, o->text_len, "keep left") ||
			prefix_eq(o->text, o->text_len, "bear left") ||
			prefix_eq(o->text, o->text_len, "stay left"))) {
		o->event = 3;
		o->side = SIDE_LEFT;
	} else if (o->text && (prefix_eq(o->text, o->text_len, "slight right") ||
			       prefix_eq(o->text, o->text_len, "keep right") ||
			       prefix_eq(o->text, o->text_len, "bear right") ||
			       prefix_eq(o->text, o->text_len, "stay right"))) {
		o->event = 3;
		o->side = SIDE_RIGHT;
	}
	o->number = -1;
	o->angle = -1;
	if (type >= 30 && type <= 35) {
		if (have_exit && exitn <= 20)
			o->number = (int)exitn;
		if (have_angle && angle <= 360)
			o->angle = (int)angle;
	}
	/* Car Step puts Distance at field 1. A later field 6 is a distance
	 * only when it carries units or a display string, so a maneuver
	 * varint is not read as metres. */
	{
		const uint8_t *dist, *diste;
		unsigned tm = 0, tu = 1;
		int df = 0, e3 = -1, got = 0;

		if (car && pb_bytes(p, end, 1, &dist, &diste, &df) == 0 && df)
			got = parse_nav_distance(dist, diste, &tm, &tu, &e3);
		if (!got) {
			df = 0;
			if (pb_bytes(p, end, 6, &dist, &diste, &df) == 0 && df &&
			    explicit_distance(dist, diste, &tm, &tu, &e3))
				got = 1;
		}
		if (got) {
			o->step_has_dist = 1;
			o->step_meters = (int)tm;
			o->step_units = (int)tu;
			o->step_e3 = e3;
		}
	}
	o->has_turn = 1;
	return 0;
}

static int display_e3(unsigned meters, int units)
{
	uint64_t e3 = 0;

	if (units == 2 || units == 3)
		e3 = meters;
	else if (units == 4 || units == 5)
		e3 = ((uint64_t)meters * 651733ull) >> 20;
	else if (units == 6)
		e3 = ((uint64_t)meters * 104987ull) >> 5;
	else if (units == 7)
		e3 = ((uint64_t)meters * 69991ull) >> 6;
	if (e3 > 1000000000ull)
		return -1;
	return (int)e3;
}

/* "6.7" or "6,7" -> whole plus thousandths. The unit is a separate field. */
static int parse_display_number(const uint8_t *s, unsigned n,
				unsigned *whole, unsigned *milli)
{
	unsigned i = 0, w = 0, m = 0, digits = 0;
	int saw = 0;

	while (i < n && s[i] == ' ')
		i++;
	while (i < n && s[i] >= '0' && s[i] <= '9') {
		if (w < 1000000u)
			w = w * 10u + (unsigned)(s[i] - '0');
		saw = 1;
		i++;
	}
	if (i < n && (s[i] == '.' || s[i] == ',')) {
		i++;
		while (i < n && s[i] >= '0' && s[i] <= '9' && digits < 3) {
			m = m * 10u + (unsigned)(s[i] - '0');
			digits++;
			i++;
		}
		while (digits < 3) {
			m *= 10u;
			digits++;
		}
		saw = 1;
	}
	if (!saw)
		return 0;
	*whole = w;
	*milli = m;
	return 1;
}

static int display_to_meters(unsigned whole, unsigned milli, unsigned units,
			     unsigned *meters)
{
	if (milli > 999u)
		return 0;
	if (units == 1) {
		*meters = whole;
		return 1;
	}
	/* Thousandths of a kilometre are already metres. */
	if (units == 2 || units == 3) {
		if (whole > 2000000u)
			return 0;
		*meters = whole * 1000u + milli;
		return 1;
	}
	/* 1648/1024 is 1.609, so a thousandth of a mile becomes metres. */
	if (units == 4 || units == 5) {
		if (whole > 2000000u)
			return 0;
		*meters = whole * 1609u + ((milli * 1648u) >> 10);
		return 1;
	}
	if (units == 6) {
		if (whole > 3000000u)
			return 0;
		*meters = (whole * 1250u) >> 12;
		return 1;
	}
	if (units == 7) {
		if (whole > 1000000u)
			return 0;
		*meters = (whole * 3741u) >> 12;
		return 1;
	}
	return 0;
}

/* NavigationDistance / car Distance: meters=1, display_value=2, units=3. */
static int parse_nav_distance(const uint8_t *p, const uint8_t *end,
			      unsigned *meters, unsigned *units, int *shown_e3)
{
	const uint8_t *ds, *dse;
	unsigned tm = 0, tu = 1, whole = 0, milli = 0, shown = 0;
	int hm = 0, hu = 0, hd = 0, hn = 0;

	*shown_e3 = -1;
	if (pb_u32(p, end, 1, &tm, &hm) < 0)
		return 0;
	if (pb_u32(p, end, 3, &tu, &hu) < 0)
		return 0;
	if (pb_bytes(p, end, 2, &ds, &dse, &hd) < 0)
		return 0;
	if (hd)
		hn = parse_display_number(ds, (unsigned)(dse - ds), &whole,
					  &milli);
	/* The phone's own rounding, so the cluster shows what Maps shows. */
	if (hn && hu && tu >= 2 && tu <= 7 && whole <= 1000000u)
		*shown_e3 = (int)(whole * 1000u + milli);
	if (hm) {
		if (!hu || tu < 1 || tu > 7)
			tu = 1;
		*meters = tm;
		*units = tu;
		return 1;
	}
	if (!hn)
		return 0;
	/* Maps often omits units. A decimal means km/mi display; plain
	 * digits are metres. Prefer the stated unit when it is 1..7. */
	if (!hu || tu < 1 || tu > 7)
		tu = (milli != 0) ? 2u : 1u;
	if (!display_to_meters(whole, milli, tu, &shown))
		return 0;
	*meters = shown;
	*units = tu;
	return 1;
}

/* A distance submessage that states its unit or its display text. */
static int explicit_distance(const uint8_t *p, const uint8_t *end,
			     unsigned *meters, unsigned *units, int *shown_e3)
{
	const uint8_t *ds, *dse;
	unsigned tu = 0;
	int hu = 0, hd = 0;

	if (pb_u32(p, end, 3, &tu, &hu) < 0)
		return 0;
	if (pb_bytes(p, end, 2, &ds, &dse, &hd) < 0)
		return 0;
	if (!hu && !hd)
		return 0;
	return parse_nav_distance(p, end, meters, units, shown_e3);
}

static void take_name(NavOut *o, const uint8_t *s, unsigned n)
{
	if (o->dest_name_len || !text_name(s, n))
		return;
	o->dest_name = s;
	o->dest_name_len = trim_text(s, n);
}

static int time_value(unsigned v)
{
	if (v <= 0x93a80u)
		return 1;
	if (v >= 500000000u && v <= 2147483647u)
		return 1;
	return 0;
}

/* Google Maps puts an undocumented field 2 on a charger destination:
 * {1 departure energy Wh, 2 charger power W, 3 planned charging time s}, -1 for none.
 * Plain destinations have no field 2. True for a well formed message with a power above
 * CHARGER_MIN_W; exactly CHARGER_MIN_W does not count. */
static int dest_is_charger(const uint8_t *p, const uint8_t *end)
{
	const uint8_t *c, *ce;
	int fd = 0;
	unsigned power = 0;
	int hp = 0;

	if (pb_bytes(p, end, 2, &c, &ce, &fd) != 0 || !fd || ce <= c)
		return 0;
	if (pb_u32(c, ce, 2, &power, &hp) != 0 || !hp)
		return 0;
	return (int)power > CHARGER_MIN_W;
}

/* First destination. Accepts:
 *   GAL NavigationDestinationDistance: distance=1, seconds=3
 *   address at 1, distance at 2, seconds at 4
 *   car Destination: title=1, address=2, Distance=3, Timestamp=4
 */
static void parse_destination(const uint8_t *p, const uint8_t *end, NavOut *o)
{
	const uint8_t *dd, *dde, *tsmsg, *tsende;
	unsigned tm = 0, tu = 1, ts = 0;
	int fd = 0, hm = 0, hs = 0, ht = 0, e3;

	if (o->has_trip && o->dest_name_len)
		return;
	fd = 0;
	if (pb_bytes(p, end, 1, &dd, &dde, &fd) == 0 && fd && dde > dd) {
		if (text_name(dd, (unsigned)(dde - dd)))
			take_name(o, dd, (unsigned)(dde - dd));
		else if (!o->has_trip &&
			 parse_nav_distance(dd, dde, &tm, &tu, &e3))
			hm = 1;
	}
	fd = 0;
	if (pb_bytes(p, end, 2, &dd, &dde, &fd) == 0 && fd && dde > dd) {
		if (text_name(dd, (unsigned)(dde - dd)))
			take_name(o, dd, (unsigned)(dde - dd));
		else if (!hm && !o->has_trip &&
			 parse_nav_distance(dd, dde, &tm, &tu, &e3))
			hm = 1;
	}
	if (!hm && !o->has_trip) {
		fd = 0;
		if (pb_bytes(p, end, 3, &dd, &dde, &fd) == 0 && fd &&
		    parse_nav_distance(dd, dde, &tm, &tu, &e3))
			hm = 1;
	}
	if (!o->has_trip && pb_u32(p, end, 3, &ts, &hs) == 0 && hs &&
	    !time_value(ts))
		hs = 0;
	/* A later field must not replace a duration that already parsed.
	 * Google sends seconds at field 3 and sometimes a non-time at 4. */
	ht = 0;
	if (!o->has_trip) {
		unsigned ts4 = 0;
		int h4 = 0;

		if (pb_u32(p, end, 4, &ts4, &h4) == 0 && h4 &&
		    time_value(ts4)) {
			ts = ts4;
			hs = 1;
		}
	}
	if (!hs) {
		ht = 0;
		if (pb_bytes(p, end, 4, &tsmsg, &tsende, &ht) == 0 && ht) {
			unsigned sec = 0;
			int hsec = 0;

			if (pb_u32(tsmsg, tsende, 1, &sec, &hsec) == 0 && hsec &&
			    sec >= 500000000u && sec <= 2147483647u) {
				hs = 1;
				ts = sec;
			}
		}
	}
	if (o->has_trip)
		return;
	if (!hm && !hs)
		return;
	o->has_trip = 1;
	o->trip_meters = hm ? (int)tm : -1;
	o->trip_units = (int)tu;
	if (hs)
		o->trip_seconds = (int)ts;
	else
		o->trip_seconds = -1;
}

/* Repeated field 2. The first destination is parsed. Count decides the flag. */
static int count_dest(const uint8_t *p, const uint8_t *end, NavOut *o)
{
	const uint8_t *cur = p, *d, *de;
	int n = 0, rc;

	o->has_est = 0;
	o->est_point = 0;
	o->charger = 0;
	for (;;) {
		rc = pb_next_bytes(&cur, end, 2, &d, &de);
		if (rc <= 0)
			break;
		if (n == 0) {
			parse_destination(d, de, o);
			o->charger = dest_is_charger(d, de);
		}
		n++;
		if (n >= 8)
			break;
	}
	if (rc < 0)
		return -1;
	if (n > 0) {
		o->has_est = 1;
		o->est_point = (n > 1) ? 1 : 0;
	}
	return 0;
}

/* LaneDirection.Shape: 1 straight, 2 slight left, 3 slight right, 4 left,
 * 5 right, 6 sharp left, 7 sharp right, 8 u-turn left, 9 u-turn right.
 * Cluster lane arrows have no right-hand u-turn, so 9 draws nothing. */
static int lane_icon(unsigned shape)
{
	static const uint8_t map[10] = {
		0, 1, 8, 2, 7, 3, 6, 4, 5, 0
	};

	if (shape > 9)
		return 0;
	return map[shape];
}

/* Step field 3 is repeated Lane. Each lane is repeated LaneDirection:
 * shape at field 1, highlighted at field 2. */
static int parse_lanes(const uint8_t *p, const uint8_t *end, NavOut *o)
{
	const uint8_t *cur = p;
	int rc;

	o->lane_n = 0;
	for (;;) {
		const uint8_t *lane, *lanee, *dcur, *dir, *dire;
		int nslot = 0, mark = 1, any = 0;
		int i;

		rc = pb_next_bytes(&cur, end, 3, &lane, &lanee);
		if (rc <= 0)
			break;
		if (o->lane_n >= 8)
			continue;
		dcur = lane;
		for (;;) {
			unsigned shape = 0, hi = 0;
			int hs = 0, hh = 0, icon, dr;

			dr = pb_next_bytes(&dcur, lanee, 1, &dir, &dire);
			if (dr < 0)
				return -1;
			if (dr == 0)
				break;
			any = 1;
			if (pb_u32(dir, dire, 1, &shape, &hs) < 0)
				return -1;
			if (pb_u32(dir, dire, 2, &hi, &hh) < 0)
				return -1;
			if (hh && hi)
				mark = 2;
			icon = hs ? lane_icon(shape) : 0;
			if (icon && nslot < 3)
				o->lane_icon[o->lane_n][nslot++] = (uint8_t)icon;
		}
		if (!any || nslot == 0)
			continue;
		for (i = nslot; i < 3; i++)
			o->lane_icon[o->lane_n][i] = 0;
		o->lane_mark[o->lane_n] = (uint8_t)mark;
		o->lane_n++;
	}
	return rc < 0 ? -1 : 0;
}

/* Repeated field 1. Step 0 is the current arrow. Later steps join the
 * turn list only when that step itself carries a distance. */
static int fill_steps(const uint8_t *p, const uint8_t *end, NavOut *o)
{
	const uint8_t *cur = p, *step, *stepe;
	int n = 0, rc;

	o->preview_n = 0;
	o->saw_steps = 0;
	o->has_turn = 0;
	for (;;) {
		NavOut one;
		int i;

		rc = pb_next_bytes(&cur, end, 1, &step, &stepe);
		if (rc <= 0)
			break;
		one.has_turn = 0;
		one.text = 0;
		one.text_len = 0;
		one.event = 0;
		one.side = 0;
		one.angle = -1;
		one.number = -1;
		one.step_has_dist = 0;
		one.step_meters = 0;
		one.step_units = 1;
		one.step_e3 = -1;
		if (parse_step(step, stepe, &one) < 0)
			return -1;
		if (!o->saw_steps) {
			o->has_turn = one.has_turn;
			o->event = one.event;
			o->side = one.side;
			o->angle = one.angle;
			o->number = one.number;
			o->text = one.text;
			o->text_len = one.text_len;
			o->saw_steps = 1;
			if (parse_lanes(step, stepe, o) < 0)
				return -1;
		} else if (one.has_turn && one.step_has_dist &&
			   o->preview_n < 3) {
			i = o->preview_n;
			o->preview[i].event = one.event;
			o->preview[i].side = one.side;
			o->preview[i].angle = one.angle;
			o->preview[i].number = one.number;
			o->preview[i].meters = one.step_meters;
			o->preview[i].units = one.step_units;
			o->preview[i].display_e3 = one.step_e3;
			o->preview[i].text = one.text;
			o->preview[i].text_len = one.text_len;
			o->preview_n = i + 1;
		}
		if (++n >= 8)
			break;
	}
	return rc < 0 ? -1 : 0;
}

static int parse_position(const uint8_t *p, const uint8_t *end, NavOut *o)
{
	const uint8_t *step, *stepe, *dist, *diste;
	unsigned meters = 0, units = 1;
	int found = 0, have_m = 0, have_u = 0;
	int e3, shown_e3 = -1;

	o->has_dist = 0;
	if (pb_bytes(p, end, 1, &step, &stepe, &found) < 0)
		return -1;
	if (found) {
		found = 0;
		if (pb_bytes(step, stepe, 1, &dist, &diste, &found) == 0 &&
		    found) {
			if (parse_nav_distance(dist, diste, &meters, &units,
					       &shown_e3)) {
				have_m = 1;
				have_u = 1;
			}
		}
		if (have_m) {
			if (!have_u || units < 1 || units > 7)
				units = 1;
			e3 = (shown_e3 >= 0) ? shown_e3 :
				display_e3(meters, (int)units);
			if (e3 < 0) {
				units = 1;
				e3 = 0;
			}
			o->has_dist = 1;
			o->meters = (int)meters;
			o->units = (int)units;
			o->display_e3 = e3;
		}
	}

	/* Field 2: destination_distances / destinations. The first is the
	 * stop being driven to. More than one means that stop is a via. */
	if (count_dest(p, end, o) < 0)
		return -1;
	/* Text in a destination distance is the formatted arrival time. */
	o->dest_name = 0;
	o->dest_name_len = 0;
	return 0;
}

static int nav_decode(int type, const uint8_t *data, int len, NavOut *o)
{
	const uint8_t *p, *end;

	o->has_turn = 0;
	o->has_dist = 0;
	o->has_trip = 0;
	o->trip_meters = -1;
	o->trip_seconds = -1;
	o->trip_units = 1;
	o->text = 0;
	o->text_len = 0;
	o->dest_name = 0;
	o->dest_name_len = 0;
	o->has_est = 0;
	o->est_point = 0;
	o->charger = 0;
	o->saw_steps = 0;
	o->lane_n = 0;
	o->preview_n = 0;
	o->step_has_dist = 0;
	if (!data || len < 0 || (unsigned)len > 262144u)
		return -1;
	p = data;
	end = data + len;
	if (type == MSG_STATE) {
		if (fill_steps(p, end, o) < 0)
			return -1;
		/* Destination at field 2, same shape as position field 2. */
		if (count_dest(p, end, o) < 0)
			return -1;
		/* Position messages carry the live remainder and ETA.
		 * Emitting the same fields from the state races them and
		 * the cluster distance flickers. The name still comes from here. */
		o->has_trip = 0;
		o->trip_meters = -1;
		o->trip_seconds = -1;
		return 0;
	}
	if (type == MSG_POSITION)
		return parse_position(p, end, o);
	return -1;
}

static void s_prep(unsigned *obj)
{
	int i;

	for (i = 0; i < 8; i++)
		obj[i] = 0;
	obj[4] = (unsigned)(uintptr_t)obj;
	obj[5] = (unsigned)(uintptr_t)obj;
}

static void emit_turn(void *cb, turn_fn turn, str_init_fn init,
		      str_fini_fn fini, const char *text, unsigned n,
		      int side, int event, int angle, int number)
{
	unsigned road[8], image[8];
	char empty = 0;

	if (!text || n == 0) {
		text = &empty;
		n = 0;
	}
	s_prep(road);
	s_prep(image);
	init(road, text, text + n);
	init(image, &empty, &empty);
	turn(cb, road, side, event, image, angle, number);
	fini(image);
	fini(road);
}

static void emit_lanes(void *cb, turn_fn turn, str_init_fn init,
		       str_fini_fn fini, const NavOut *o)
{
	char hex[2 + 8 * 8];
	static const char dig[] = "0123456789abcdef";
	int n = 0, i, s;

	if (o->lane_n <= 0) {
		emit_turn(cb, turn, init, fini, 0, 0, 0, LANE_EVENT, -1, -1);
		return;
	}
	hex[n++] = dig[(o->lane_n >> 4) & 15];
	hex[n++] = dig[o->lane_n & 15];
	for (i = 0; i < o->lane_n && i < 8; i++) {
		unsigned b[4];

		b[0] = o->lane_mark[i];
		b[1] = o->lane_icon[i][0];
		b[2] = o->lane_icon[i][1];
		b[3] = o->lane_icon[i][2];
		for (s = 0; s < 4; s++) {
			hex[n++] = dig[(b[s] >> 4) & 15];
			hex[n++] = dig[b[s] & 15];
		}
	}
	emit_turn(cb, turn, init, fini, hex, (unsigned)n, 0, LANE_EVENT, -1, -1);
}

/* state: one word that outlives the call (the patcher gives the cave a zeroed word in the
 * library's writable segment). Bit 0 is "destinations[0] of the last 0x8006 is a DC charger". */
int nav_bridge(void *endpoint, int type, const uint8_t *data, int len,
	       turn_fn turn, dist_fn dist, str_init_fn init, str_fini_fn fini,
	       volatile uint32_t *state)
{
	NavOut o;
	char empty = 0;
	void *cb;
	int i;

	if (type != MSG_STATE && type != MSG_POSITION)
		return -253;
	if (!endpoint || !turn || !dist || !init || !fini)
		return 0;
	cb = *(void **)((char *)endpoint + CB_OFF);
	if (!cb)
		return 0;
	if (nav_decode(type, data, len, &o) < 0)
		return 0;
	if (type == MSG_STATE && state)
		*state = o.charger ? 1u : 0u;
	if (o.has_turn)
		emit_turn(cb, turn, init, fini, (const char *)o.text,
			  o.text_len, o.side, o.event, o.angle, o.number);
	if (o.has_dist)
		dist(cb, o.meters, 0, o.display_e3, o.units);
	for (i = 0; i < o.preview_n && i < 3; i++) {
		int exitn = o.preview[i].number;
		int packed = (o.preview[i].event & 0xff) |
			((exitn < 0 ? 0xff : exitn) << 8);

		emit_turn(cb, turn, init, fini,
			  (const char *)o.preview[i].text,
			  o.preview[i].text_len, o.preview[i].side,
			  PREVIEW_EVENT + i, o.preview[i].angle, packed);
		dist(cb, o.preview[i].meters, 0, o.preview[i].display_e3,
		     (o.preview[i].units & 0xff) | PREVIEW_BIT | (i << 10));
	}
	if (o.preview_n > 0)
		emit_turn(cb, turn, init, fini, &empty, 0, 0, PREVIEW_END,
			  -1, o.preview_n);
	/* 0x100 marks a trip. 0x800 plus bit 12 is the finish/via flag. 0x10000 means the
	 * stop being driven to is a DC fast charger (from the last 0x8006). */
	if (o.has_trip) {
		int u = (o.trip_units & 0xff) | TRIP_BIT;

		if (state && (*state & 1u))
			u |= CHARGER_BIT;

		if (o.has_est)
			u |= EST_BIT | ((o.est_point & 15) << 12);
		dist(cb, o.trip_meters, o.trip_seconds, 0, u);
	}
	if (o.dest_name && o.dest_name_len)
		emit_turn(cb, turn, init, fini, (const char *)o.dest_name,
			  o.dest_name_len, 0, DEST_NAME_EVENT, -1,
			  o.has_est ? o.est_point : -1);
	else if (type == MSG_STATE && o.has_est)
		/* A destination with no title must drop the previous name.
		 * Position updates omit the name on purpose and do not clear it. */
		emit_turn(cb, turn, init, fini, &empty, 0, 0, DEST_NAME_EVENT,
			  -1, o.est_point);
	if (type == MSG_STATE && o.saw_steps)
		emit_lanes(cb, turn, init, fini, &o);
	return 0;
}

#ifdef HOST_TEST
#include <stdio.h>
#include <string.h>

static int g_fail;
/* livepatch points this at the cave copied out of a patched library. */
static uint32_t g_state;
static int (*g_nav)(void *, int, const uint8_t *, int, turn_fn, dist_fn,
		    str_init_fn, str_fini_fn, volatile uint32_t *) = nav_bridge;

static void expect(int cond, const char *msg)
{
	if (!cond) {
		fprintf(stderr, "FAIL %s\n", msg);
		g_fail = 1;
	}
}

static int enc_var(uint8_t *d, unsigned v)
{
	int n = 0;

	do {
		uint8_t c = (uint8_t)(v & 0x7f);
		v >>= 7;
		if (v)
			c |= 0x80;
		d[n++] = c;
	} while (v);
	return n;
}

static int enc_key(uint8_t *d, int field, int wire)
{
	return enc_var(d, (unsigned)((field << 3) | wire));
}

static int enc_bytes(uint8_t *d, int field, const uint8_t *b, int n)
{
	int i = enc_key(d, field, 2);

	i += enc_var(d + i, (unsigned)n);
	memcpy(d + i, b, (size_t)n);
	return i + n;
}

static int enc_u32(uint8_t *d, int field, unsigned v)
{
	int i = enc_key(d, field, 0);

	return i + enc_var(d + i, v);
}

static int enc_str(uint8_t *d, int field, const char *s)
{
	return enc_bytes(d, field, (const uint8_t *)s, (int)strlen(s));
}

static int unhex(uint8_t *d, const char *s)
{
	int n = 0;

	while (s[0] && s[1]) {
		unsigned hi = (unsigned)(s[0] <= '9' ? s[0] - '0' : s[0] - 'a' + 10);
		unsigned lo = (unsigned)(s[1] <= '9' ? s[1] - '0' : s[1] - 'a' + 10);

		d[n++] = (uint8_t)(hi << 4 | lo);
		s += 2;
	}
	return n;
}

static char g_log[64];
static int g_logn;
static char g_text[128];
static int g_inits;
static int g_side, g_event, g_angle, g_number;
static int g_meters, g_e3, g_units;
static int g_turns, g_dists;
static int g_trips, g_trip_meters, g_trip_seconds, g_trip_units;
static char g_dest[128];
static int g_dest_turns;
static char g_road[128];
static int g_previews, g_preview_dists, g_preview_meters, g_preview_units;
static int g_preview_ev, g_preview_side, g_preview_packed, g_preview_angle;
static int g_preview_end, g_est;
static char g_preview_name[128];
static char g_lane[80];
static int g_lanes;

static void note(char c)
{
	if (g_logn < (int)sizeof g_log - 1)
		g_log[g_logn++] = c;
}

static void fake_init(void *obj, const char *begin, const char *end)
{
	unsigned *w = obj;

	note('I');
	expect(w[5] == (unsigned)(uintptr_t)obj, "string object prepped");
	expect(end >= begin, "string range");
	/* Road is the even init. An empty road is a real clear, not the
	 * empty image that follows it. */
	if (end > begin) {
		expect((unsigned)(end - begin) < sizeof g_text, "text fits");
		memcpy(g_text, begin, (size_t)(end - begin));
		g_text[end - begin] = 0;
	} else if ((g_inits & 1) == 0)
		g_text[0] = 0;
	g_inits++;
}

static void fake_fini(void *obj)
{
	(void)obj;
	note('F');
}

static void fake_turn(void *self, void *road, int side, int event, void *image,
		      int angle, int number)
{
	(void)self;
	(void)road;
	(void)image;
	note('T');
	if (event == PREVIEW_END) {
		g_preview_end = number;
		return;
	}
	if (event >= PREVIEW_EVENT && event < PREVIEW_END) {
		g_previews++;
		g_preview_ev = event;
		g_preview_side = side;
		g_preview_angle = angle;
		g_preview_packed = number;
		strncpy(g_preview_name, g_text, sizeof g_preview_name - 1);
		g_preview_name[sizeof g_preview_name - 1] = 0;
		return;
	}
	if (event == LANE_EVENT) {
		g_lanes++;
		strncpy(g_lane, g_text, sizeof g_lane - 1);
		g_lane[sizeof g_lane - 1] = 0;
		return;
	}
	if (event == DEST_NAME_EVENT) {
		g_dest_turns++;
		if (number >= 0)
			g_est = number;
		if (g_text[0]) {
			strncpy(g_dest, g_text, sizeof g_dest - 1);
			g_dest[sizeof g_dest - 1] = 0;
		} else
			g_dest[0] = 0;
		return;
	}
	g_turns++;
	memcpy(g_road, g_text, sizeof g_road);
	g_side = side;
	g_event = event;
	g_angle = angle;
	g_number = number;
}

static void fake_dist(void *self, int meters, int seconds, int display_e3,
		      int units)
{
	(void)self;
	note('D');
	if (units & PREVIEW_BIT) {
		g_preview_dists++;
		g_preview_meters = meters;
		g_preview_units = units;
		return;
	}
	if (units & TRIP_BIT) {
		g_trips++;
		g_trip_meters = meters;
		g_trip_seconds = seconds;
		g_trip_units = units;
		return;
	}
	(void)seconds;
	g_dists++;
	g_meters = meters;
	g_e3 = display_e3;
	g_units = units;
}

static void reset(void)
{
	g_state = 0;
	g_logn = 0;
	g_log[0] = 0;
	g_text[0] = 0;
	g_inits = 0;
	g_turns = g_dists = g_trips = 0;
	g_side = g_event = g_angle = g_number = 0;
	g_meters = g_e3 = g_units = 0;
	g_trip_meters = g_trip_seconds = g_trip_units = 0;
	g_dest[0] = 0;
	g_dest_turns = 0;
	g_previews = g_preview_dists = 0;
	g_preview_meters = g_preview_units = 0;
	g_preview_ev = g_preview_side = g_preview_packed = g_preview_angle = 0;
	g_preview_end = -1;
	g_est = -1;
	g_preview_name[0] = 0;
	g_lane[0] = 0;
	g_lanes = 0;
}

struct Ep {
	char pad[CB_OFF];
	void *cb;
};

static int call(int type, const uint8_t *buf, int n)
{
	struct Ep ep;
	void *sentinel = &ep;

	memset(&ep, 0, sizeof ep);
	ep.cb = sentinel;
	return g_nav(&ep, type, buf, n, fake_turn, fake_dist, fake_init,
			  fake_fini, &g_state);
}

static int state_turn(uint8_t *buf, unsigned maneuver, const char *cue,
		      const char *road, unsigned exitn, int with_exit,
		      unsigned angle, int with_angle)
{
	uint8_t man[32], step[160], cueb[96], roadb[128];
	int mn = 0, sn, cn = 0, rn = 0;

	mn += enc_u32(man + mn, 1, maneuver);
	if (with_exit)
		mn += enc_u32(man + mn, 2, exitn);
	if (with_angle)
		mn += enc_u32(man + mn, 3, angle);
	sn = enc_bytes(step, 1, man, mn);
	if (road) {
		rn = enc_str(roadb, 1, road);
		sn += enc_bytes(step + sn, 2, roadb, rn);
	}
	if (cue) {
		cn = enc_str(cueb, 1, cue);
		sn += enc_bytes(step + sn, 4, cueb, cn);
	}
	return enc_bytes(buf, 1, step, sn);
}

static int position(uint8_t *buf, unsigned meters, int with_units,
		    unsigned units)
{
	uint8_t dist[16], step[32];
	int dn = 0, sn;

	dn += enc_u32(dist + dn, 1, meters);
	if (with_units)
		dn += enc_u32(dist + dn, 3, units);
	sn = enc_bytes(step, 1, dist, dn);
	return enc_bytes(buf, 1, step, sn);
}

/* 0x8006 with one destination: a title at 1 and, by mode, the undocumented field 2.
 * mode 0 none (a plain address), 1 charger {Wh, W, s} with power w (negative: -1, a ten
 * byte varint), 2 a text address at field 2. */
static int state_dest(uint8_t *buf, int mode, int w, const char *title)
{
	uint8_t d[96], c[32];
	int dn = 0, cn = 0;

	dn += enc_str(d + dn, 1, title);
	if (mode == 1) {
		cn += enc_u32(c + cn, 1, 60000);
		if (w < 0) {
			static const uint8_t neg1[] = {0x10, 0xff, 0xff, 0xff, 0xff, 0xff,
						       0xff, 0xff, 0xff, 0xff, 0x01};

			memcpy(c + cn, neg1, sizeof neg1);
			cn += (int)sizeof neg1;
		} else
			cn += enc_u32(c + cn, 2, (unsigned)w);
		cn += enc_u32(c + cn, 3, 1500);
		dn += enc_bytes(d + dn, 2, c, cn);
	} else if (mode == 2)
		dn += enc_str(d + dn, 2, "5 Oak Ave");
	return enc_bytes(buf, 2, d, dn);
}

/* 0x8007 with a trip: 6.7 km, 900 s */
static int pos_trip(uint8_t *buf)
{
	uint8_t td[32], sd[48], dd[32], de[64];
	int tn = 0, sn = 0, dn = 0, en = 0, n;

	tn += enc_u32(td + tn, 1, 483);
	tn += enc_str(td + tn, 2, "0.3");
	tn += enc_u32(td + tn, 3, 5);
	sn += enc_bytes(sd + sn, 1, td, tn);
	sn += enc_u32(sd + sn, 2, 40);
	dn += enc_u32(dd + dn, 1, 6700);
	dn += enc_str(dd + dn, 2, "6.7");
	dn += enc_u32(dd + dn, 3, 3);
	en += enc_bytes(de + en, 1, dd, dn);
	en += enc_str(de + en, 2, "3:45 PM");
	en += enc_u32(de + en, 3, 900);
	en += enc_u32(de + en, 4, 700000);
	n = enc_bytes(buf, 1, sd, sn);
	n += enc_bytes(buf + n, 2, de, en);
	return n;
}

#ifdef LIVEPATCH
int nav_harness(void)
#else
int main(void)
#endif
{
	uint8_t buf[256], step2[64], both[320];
	int n, n2;
	struct Ep ep;

	/* #125, through the message path so the shipped cave is what runs on the unit: a complete
	 * name keeps its last character, and a long one is cut on a character boundary */
	{
		char name[128];

		reset();
		n = state_turn(buf, 11, 0, "\xd1\x83\xd0\xbb. \xd0\x9f\xd0\xbe\xd0\xbb\xd0\xb5", 0, 0, 0, 0);
		call(MSG_STATE, buf, n);
		expect(strcmp(g_road, "\xd1\x83\xd0\xbb. \xd0\x9f\xd0\xbe\xd0\xbb\xd0\xb5") == 0,
		       "short name keeps its last 2-byte char");
		for (n = 0; n < 98; n += 2)
			memcpy(name + n, "\xd0\xb5", 2);
		name[98] = 0;
		reset();
		n = state_turn(buf, 11, 0, name, 0, 0, 0, 0);
		call(MSG_STATE, buf, n);
		expect(strlen(g_road) == 96 && (uint8_t)g_road[95] == 0xb5, "cut after a whole char");
		name[0] = 'x';
		for (n = 1; n < 99; n += 2)
			memcpy(name + n, "\xd0\xb5", 2);
		name[99] = 0;
		reset();
		n = state_turn(buf, 11, 0, name, 0, 0, 0, 0);
		call(MSG_STATE, buf, n);
		expect(strlen(g_road) == 95, "cut inside a char backs up");
	}

	reset();
	n = state_turn(buf, 8, "Turn right", "Main St", 0, 0, 0, 0);
	expect(call(MSG_STATE, buf, n) == 0, "turn status");
	expect(g_turns == 1, "one turn");
	expect(g_event == 4 && g_side == SIDE_RIGHT, "turn right");
	expect(g_angle == -1 && g_number == -1, "plain turn angle");
	expect(strcmp(g_road, "Turn right") == 0, "cue preferred");
	expect(strcmp(g_log, "IITFFIITFF") == 0, "init both, turn, fini both");
	expect(g_lanes == 1 && g_lane[0] == 0, "a turn without lanes clears them");

	reset();
	n = state_turn(buf, 1, "Head northeast", 0, 0, 0, 0, 0);
	call(MSG_STATE, buf, n);
	expect(g_event == EV_STRAIGHT && g_side == SIDE_UNSPEC, "depart arrow");
	expect(strcmp(g_road, "Head northeast") == 0, "depart text");

	reset();
	n = state_turn(buf, 39, "Arrive", 0, 0, 0, 0, 0);
	call(MSG_STATE, buf, n);
	expect(g_event == 19 && g_side == SIDE_UNSPEC, "destination ahead");

	reset();
	n = state_turn(buf, 42, "Destination", 0, 0, 0, 0, 0);
	call(MSG_STATE, buf, n);
	expect(g_event == 19 && g_side == SIDE_RIGHT, "destination right");

	reset();
	n = state_turn(buf, 11, 0, "U turn", 0, 0, 0, 0);
	call(MSG_STATE, buf, n);
	expect(g_event == 6 && g_side == SIDE_LEFT, "u-turn left");
	expect(strcmp(g_road, "U turn") == 0, "road name fallback");

	reset();
	n = state_turn(buf, 30, "Roundabout", 0, 3, 1, 90, 1);
	call(MSG_STATE, buf, n);
	expect(g_event == 13 && g_number == 3 && g_angle == 90, "roundabout");

	reset();
	n = state_turn(buf, 34, "Roundabout", 0, 2, 1, 270, 1);
	call(MSG_STATE, buf, n);
	expect(g_event == 13 && g_side == SIDE_LEFT, "ccw side");

	reset();
	n = state_turn(buf, 3, "Keep left", 0, 0, 0, 0, 0);
	call(MSG_STATE, buf, n);
	expect(g_event == 3 && g_side == SIDE_LEFT, "keep left");

	reset();
	n = state_turn(buf, 5, "Slight left", 0, 0, 0, 0, 0);
	call(MSG_STATE, buf, n);
	expect(g_event == 3 && g_side == SIDE_LEFT, "slight left");

	reset();
	n = state_turn(buf, 6, "Bear right", 0, 0, 0, 0, 0);
	call(MSG_STATE, buf, n);
	expect(g_event == 3 && g_side == SIDE_RIGHT, "slight right");

	reset();
	n = state_turn(buf, 13, "Ramp", 0, 0, 0, 0, 0);
	call(MSG_STATE, buf, n);
	expect(g_event == 3 && g_side == SIDE_LEFT, "slight on-ramp is a lean");

	reset();
	n = state_turn(buf, 15, "Ramp", 0, 0, 0, 0, 0);
	call(MSG_STATE, buf, n);
	expect(g_event == 7 && g_side == SIDE_LEFT, "normal on-ramp stays a ramp");

	reset();
	n = state_turn(buf, 25, "Fork", 0, 0, 0, 0, 0);
	call(MSG_STATE, buf, n);
	expect(g_event == 9 && g_side == SIDE_LEFT, "fork left stays a fork");

	reset();
	n = state_turn(buf, 21, "Stay left", 0, 0, 0, 0, 0);
	call(MSG_STATE, buf, n);
	expect(g_event == 3 && g_side == SIDE_LEFT, "stay left");

	reset();
	n = state_turn(buf, 8, "Slight right", 0, 0, 0, 0, 0);
	call(MSG_STATE, buf, n);
	expect(g_event == 3 && g_side == SIDE_RIGHT, "cue overrides a full turn");

	reset();
	n = position(buf, 260, 1, 1);
	expect(call(MSG_POSITION, buf, n) == 0, "distance status");
	expect(g_dists == 1 && g_meters == 260 && g_units == 1, "260 m");
	expect(g_turns == 0 && g_trips == 0, "distance does not invent a turn");

	reset();
	{
		uint8_t distb[24], destb[48];
		int dn = 0, zn;

		dn += enc_u32(distb + dn, 1, 6700);
		dn += enc_u32(distb + dn, 3, 2);
		zn = enc_bytes(destb, 1, distb, dn);
		zn += enc_u32(destb + zn, 3, 900);
		n = position(buf, 260, 1, 1);
		memcpy(both, buf, (size_t)n);
		n += enc_bytes(both + n, 2, destb, zn);
		expect(call(MSG_POSITION, both, n) == 0, "trip status");
		expect(g_dists == 1 && g_meters == 260 && g_units == 1,
		       "step distance kept");
		expect(g_trips == 1 && g_trip_meters == 6700 &&
			       g_trip_seconds == 900 &&
			       g_trip_units == (2 | TRIP_BIT | EST_BIT),
		       "6.7 km and 15 min");
	}

	reset();
	{
		uint8_t distb[32], destb[64];
		int dn = 0, zn;
		const char *shown = "6.7";

		dn += enc_str(distb + dn, 2, shown);
		dn += enc_u32(distb + dn, 3, 2);
		zn = enc_bytes(destb, 1, distb, dn);
		zn += enc_u32(destb + zn, 3, 900);
		n = position(buf, 260, 1, 1);
		memcpy(both, buf, (size_t)n);
		n += enc_bytes(both + n, 2, destb, zn);
		expect(call(MSG_POSITION, both, n) == 0, "display trip");
		expect(g_trips == 1 && g_trip_meters == 6700 &&
			       g_trip_seconds == 900 &&
			       g_trip_units == (2 | TRIP_BIT | EST_BIT),
		       "display 6.7 km");
	}

	reset();
	{
		uint8_t distb[32], destb[64];
		int dn = 0, zn;
		const char *shown = "6.7";

		/* Display text without a units field: decimal => km. */
		dn += enc_str(distb + dn, 2, shown);
		zn = enc_bytes(destb, 1, distb, dn);
		zn += enc_u32(destb + zn, 3, 900);
		n = position(buf, 260, 1, 1);
		memcpy(both, buf, (size_t)n);
		n += enc_bytes(both + n, 2, destb, zn);
		expect(call(MSG_POSITION, both, n) == 0, "display no unit");
		expect(g_trips == 1 && g_trip_meters == 6700 &&
			       g_trip_seconds == 900,
		       "display 6.7 without units");
	}

	reset();
	{
		uint8_t distb[24], destb[48], ts[16];
		int dn = 0, zn, tn = 0;

		/* Car Destination: Distance at field 3, Timestamp at 4. */
		dn += enc_u32(distb + dn, 1, 6700);
		dn += enc_u32(distb + dn, 3, 2);
		zn = enc_str(destb, 1, "Home");
		zn += enc_bytes(destb + zn, 3, distb, dn);
		tn += enc_u32(ts + tn, 1, 1735689600u); /* 2025-01-01 */
		zn += enc_bytes(destb + zn, 4, ts, tn);
		n = position(buf, 260, 1, 1);
		memcpy(both, buf, (size_t)n);
		n += enc_bytes(both + n, 2, destb, zn);
		expect(call(MSG_POSITION, both, n) == 0, "car dest");
		expect(g_trips == 1 && g_trip_meters == 6700 &&
			       g_trip_seconds == 1735689600,
		       "car Destination distance+timestamp");
		expect(g_dest_turns == 0, "position text is not a name");

		/* The same Destination on NavigationState field 2 names it. */
		reset();
		n = enc_bytes(both, 2, destb, zn);
		expect(call(MSG_STATE, both, n) == 0, "state dest");
		expect(g_dest_turns == 1 && strcmp(g_dest, "Home") == 0,
		       "destination name");
		expect(g_turns == 0, "name is not a maneuver");
	}

	reset();
	{
		uint8_t distb[24], man[16], cue[32], step[160];
		int dn = 0, mn = 0, cn, sn = 0;

		/* Car Step: Distance at 1, Maneuver at 2, Cue at 5. */
		dn += enc_u32(distb + dn, 1, 500);
		mn += enc_u32(man + mn, 1, 6);
		cn = enc_str(cue, 2, "Slight right");
		sn += enc_bytes(step + sn, 1, distb, dn);
		sn += enc_bytes(step + sn, 2, man, mn);
		sn += enc_bytes(step + sn, 5, cue, cn);
		n = enc_bytes(buf, 1, step, sn);
		expect(call(MSG_STATE, buf, n) == 0, "car step");
		expect(g_event == 3 && g_side == SIDE_RIGHT, "car slight right");
		expect(strcmp(g_road, "Slight right") == 0, "car cue");
	}

	reset();
	{
		uint8_t distb[24], destb[48], state[128];
		int dn = 0, zn, sn;

		dn += enc_u32(distb + dn, 1, 6700);
		dn += enc_u32(distb + dn, 3, 2);
		zn = enc_bytes(destb, 1, distb, dn);
		zn += enc_u32(destb + zn, 3, 900);
		sn = state_turn(state, 8, "Turn right", "Main St", 0, 0, 0, 0);
		memcpy(both, state, (size_t)sn);
		sn += enc_bytes(both + sn, 2, destb, zn);
		expect(call(MSG_STATE, both, sn) == 0, "state trip");
		expect(g_turns == 1 && g_trips == 0 && g_dest_turns == 1 &&
			       g_dest[0] == 0,
		       "state keeps the turn and clears a nameless stop");
	}

	reset();
	n = position(buf, 6700, 1, 2);
	call(MSG_POSITION, buf, n);
	expect(g_units == 2 && g_e3 == 6700 && g_meters == 6700, "6.7 km");

	reset();
	n = position(buf, 1609, 1, 4);
	call(MSG_POSITION, buf, n);
	expect(g_units == 4 && g_e3 >= 999 && g_e3 <= 1001, "one mile");

	reset();
	n = position(buf, 30, 1, 6);
	call(MSG_POSITION, buf, n);
	expect(g_units == 6 && g_e3 == 98425, "30 m in feet");

	reset();
	n = position(buf, 0, 0, 0);
	call(MSG_POSITION, buf, n);
	expect(g_dists == 1 && g_meters == 0 && g_units == 1, "zero meters");

	reset();
	expect(call(MSG_STATE, buf, 0) == 0 && g_turns == 0, "empty state");
	expect(call(0x8004, buf, 0) == -253 && g_turns == 0, "legacy id untouched");
	expect(call(0x8001, buf, 1) == -253, "start still unexpected");

	reset();
	{
		uint8_t bad[3] = {0x0a, 0x20, 0x01};

		expect(call(MSG_STATE, bad, 3) == 0 && g_turns == 0,
		       "truncated swallowed");
	}

	reset();
	n = state_turn(buf, 8, "First", 0, 0, 0, 0, 0);
	n2 = state_turn(step2, 7, "Second", 0, 0, 0, 0, 0);
	memcpy(both, buf, (size_t)n);
	memcpy(both + n, step2, (size_t)n2);
	call(MSG_STATE, both, n + n2);
	expect(strcmp(g_road, "First") == 0 && g_event == 4, "first step only");
	expect(g_previews == 0 && g_preview_end < 0,
	       "a later step without a distance is not listed");

	reset();
	memset(&ep, 0, sizeof ep);
	expect(g_nav(&ep, MSG_STATE, buf, n, fake_turn, fake_dist,
			  fake_init, fake_fini, &g_state) == 0 &&
		       g_turns == 0,
	       "null callbacks object");

	reset();
	n = state_turn(buf, 36, "", "Oak", 0, 0, 0, 0);
	call(MSG_STATE, buf, n);
	expect(strcmp(g_road, "Oak") == 0 && g_event == EV_STRAIGHT,
	       "empty cue uses the road");

	/* Desktop Head Unit capture, open-android-auto active-navigation. */
	reset();
	n = unhex(both, "0a2c0a02080112120a10746f776172642048756e7465722052"
		  "6422120a10746f776172642048756e746572205264121f0a1d3330"
		  "3136205320492d333520536f7574682046726f6e74616765205264");
	expect(call(MSG_STATE, both, n) == 0, "captured 0x8006");
	expect(g_turns == 1 && g_event == EV_STRAIGHT &&
		       strcmp(g_road, "toward Hunter Rd") == 0,
	       "captured depart toward Hunter Rd");
	expect(g_dest_turns == 1 &&
		       strcmp(g_dest, "3016 S I-35 South Frontage Rd") == 0,
	       "captured destination address");
	expect(g_trips == 0, "0x8006 has no trip");

	reset();
	n = unhex(both, "0a070a051201301806");
	expect(call(MSG_POSITION, both, n) == 0, "captured 0x8007");
	expect(g_dists == 1 && g_meters == 0 && g_units == 6 && g_e3 == 0,
	       "captured 0 ft");

	reset();
	{
		uint8_t td[32], sd[48], dd[32], de[64];
		int tn = 0, sn = 0, dn = 0, en = 0;

		/* 0x8007: step 0.3 mi in 40 s; destination 6.7 km, ETA text,
		 * 900 s to arrival. */
		tn += enc_u32(td + tn, 1, 483);
		tn += enc_str(td + tn, 2, "0.3");
		tn += enc_u32(td + tn, 3, 5);
		sn += enc_bytes(sd + sn, 1, td, tn);
		sn += enc_u32(sd + sn, 2, 40);
		dn += enc_u32(dd + dn, 1, 6700);
		dn += enc_str(dd + dn, 2, "6.7");
		dn += enc_u32(dd + dn, 3, 3);
		en += enc_bytes(de + en, 1, dd, dn);
		en += enc_str(de + en, 2, "3:45 PM");
		en += enc_u32(de + en, 3, 900);
		en += enc_u32(de + en, 4, 700000);
		n = enc_bytes(both, 1, sd, sn);
		n += enc_bytes(both + n, 2, de, en);
		expect(call(MSG_POSITION, both, n) == 0, "gal position");
		expect(g_dists == 1 && g_meters == 483 && g_units == 5 &&
			       g_e3 == 300,
		       "step 0.3 mi from the display text");
		expect(g_trips == 1 && g_trip_meters == 6700 &&
			       g_trip_seconds == 900 &&
			       g_trip_units == (3 | TRIP_BIT | EST_BIT),
		       "trip 6.7 km, 900 s");
		expect(g_dest_turns == 0, "ETA text is not a name");
		expect(g_trip_seconds == 900, "a non-time field does not replace the ETA");
	}

	reset();
	n = state_turn(buf, 44, 0, "Exit roundabout", 0, 0, 0, 0);
	call(MSG_STATE, buf, n);
	expect(g_turns == 1 && g_event == 13, "gal roundabout exit uses the angle table");

	reset();
	n = state_turn(buf, 43, 0, "Roundabout", 0, 0, 0, 0);
	call(MSG_STATE, buf, n);
	expect(g_event == 13, "gal roundabout enter");

	reset();
	n = state_turn(buf, 48, 0, "Ferry", 0, 0, 0, 0);
	call(MSG_STATE, buf, n);
	expect(g_event == (112 & 31), "gal ferry right is a ferry");

	reset();
	n = state_turn(buf, 50, 0, "Ferry", 0, 0, 0, 0);
	call(MSG_STATE, buf, n);
	expect(g_event == (112 & 31), "gal ferry train right is a ferry");

	reset();
	{
		uint8_t man[16], distb[16], step[96], msg[192];
		int mn = 0, dn = 0, sn = 0;

		/* Second step carries its own metres. The first does not. */
		mn += enc_u32(man + mn, 1, 8);
		dn += enc_u32(distb + dn, 1, 1500);
		dn += enc_u32(distb + dn, 3, 1);
		sn += enc_bytes(step + sn, 1, man, mn);
		sn += enc_bytes(step + sn, 6, distb, dn);
		n = state_turn(msg, 7, "First", 0, 0, 0, 0, 0);
		n += enc_bytes(msg + n, 1, step, sn);
		expect(call(MSG_STATE, msg, n) == 0, "preview status");
		expect(g_turns == 1 && g_event == 4 && g_side == SIDE_LEFT,
		       "current turn stays the first step");
		expect(g_previews == 1 && g_preview_dists == 1 &&
			       g_preview_meters == 1500 &&
			       g_preview_ev == PREVIEW_EVENT &&
			       (g_preview_packed & 0xff) == 4 &&
			       g_preview_side == SIDE_RIGHT &&
			       g_preview_end == 1,
		       "second step with a distance is listed");
	}

	reset();
	{
		uint8_t d1[32], d2[32], msg[96];
		int a, b;

		a = enc_str(d1, 1, "Via");
		b = enc_str(d2, 1, "Home");
		n = enc_bytes(msg, 2, d1, a);
		n += enc_bytes(msg + n, 2, d2, b);
		expect(call(MSG_STATE, msg, n) == 0, "two stops");
		expect(g_dest_turns == 1 && strcmp(g_dest, "Via") == 0 &&
			       g_est == 1 && g_previews == 0,
		       "first stop is a via, later steps are not invented");
	}

	reset();
	{
		uint8_t destb[48];
		int zn;

		zn = enc_str(destb, 1, "Home");
		n = enc_bytes(buf, 2, destb, zn);
		call(MSG_STATE, buf, n);
		expect(g_est == 0 && strcmp(g_dest, "Home") == 0,
		       "one destination is the finish flag");
		n = position(buf, 1000, 1, 2);
		call(MSG_POSITION, buf, n);
		expect(g_dest_turns == 1 && strcmp(g_dest, "Home") == 0,
		       "a position update keeps the destination name");
	}

	reset();
	{
		uint8_t d0[8], d1[8], d2[8], l0[24], l1[24], l2[24];
		uint8_t man[8], step[160];
		int n0, n1, n2, a, b, c, mn, sn;

		/* straight, highlighted right, left */
		n0 = enc_u32(d0, 1, 1);
		n1 = enc_u32(d1, 1, 5);
		n1 += enc_u32(d1 + n1, 2, 1);
		n2 = enc_u32(d2, 1, 4);
		a = enc_bytes(l0, 1, d0, n0);
		b = enc_bytes(l1, 1, d1, n1);
		c = enc_bytes(l2, 1, d2, n2);
		mn = enc_u32(man, 1, 6);
		sn = enc_bytes(step, 1, man, mn);
		sn += enc_bytes(step + sn, 3, l0, a);
		sn += enc_bytes(step + sn, 3, l1, b);
		sn += enc_bytes(step + sn, 3, l2, c);
		n = enc_bytes(buf, 1, step, sn);
		expect(call(MSG_STATE, buf, n) == 0, "lanes status");
		expect(g_lanes == 1 &&
			       strcmp(g_lane, "03010100000203000001070000") == 0,
		       "three lanes, the right one highlighted");
	}

	/* Charger next stop (undocumented destinations[i] field 2). The bit rides on the trip. */
	{
		static const struct {
			int mode, w, want;
			const char *what;
		} cv[] = {
			{1, 180000, 1, "180 kW charger sets the bit"},
			{1, 7000, 0, "7 kW L2 charger does not"},
			{1, 50000, 0, "exactly 50 kW does not"},
			{1, 50001, 1, "just over 50 kW does"},
			{1, -1, 0, "power -1 (none) does not"},
			{0, 0, 0, "a plain address does not"},
			{2, 0, 0, "a text address at field 2 does not"},
		};
		unsigned i;

		for (i = 0; i < sizeof cv / sizeof cv[0]; i++) {
			uint8_t st[160], ps[160];
			int sn = state_dest(st, cv[i].mode, cv[i].w, "Destination");
			int pn = pos_trip(ps);

			reset();
			expect(call(MSG_STATE, st, sn) == 0, "charger state");
			expect(g_trips == 0, "state has no trip");
			expect(call(MSG_POSITION, ps, pn) == 0, "charger position");
			expect(g_trips == 1 && g_trip_meters == 6700 && g_trip_seconds == 900,
			       "trip still reaches the callback");
			expect(!!(g_trip_units & CHARGER_BIT) == cv[i].want, cv[i].what);
			/* the rest of the layout is exactly what it was */
			expect((g_trip_units & ~CHARGER_BIT) == (3 | TRIP_BIT | EST_BIT),
			       "charger bit leaves the other bits alone");
			expect(((g_trip_units >> 12) & 0xf) == 0 && (g_trip_units & 0xff) == 3,
			       "est_point and unit unchanged");
		}

		/* position before any state: no bit */
		reset();
		n = pos_trip(buf);
		call(MSG_POSITION, buf, n);
		expect(g_trips == 1 && !(g_trip_units & CHARGER_BIT), "position first: no bit");

		/* stays set across position updates, then clears on a plain state, an empty one */
		reset();
		n = state_dest(buf, 1, 180000, "Charger");
		call(MSG_STATE, buf, n);
		n2 = pos_trip(both);
		call(MSG_POSITION, both, n2);
		expect(g_trip_units & CHARGER_BIT, "charger bit set");
		call(MSG_POSITION, both, n2);
		expect(g_trips == 2 && (g_trip_units & CHARGER_BIT), "charger bit stays on later positions");
		n = state_dest(buf, 0, 0, "Home");
		call(MSG_STATE, buf, n);
		call(MSG_POSITION, both, n2);
		expect(!(g_trip_units & CHARGER_BIT), "plain destination clears it");
		n = state_dest(buf, 1, 180000, "Charger");
		call(MSG_STATE, buf, n);
		call(MSG_STATE, buf, 0);
		call(MSG_POSITION, both, n2);
		expect(!(g_trip_units & CHARGER_BIT), "a state with no destinations clears it");
		/* a malformed state leaves it as it was */
		n = state_dest(buf, 1, 180000, "Charger");
		call(MSG_STATE, buf, n);
		{
			uint8_t bad[3] = {0x0a, 0x20, 0x01};

			call(MSG_STATE, bad, 3);
		}
		call(MSG_POSITION, both, n2);
		expect(g_trip_units & CHARGER_BIT, "a truncated state does not change it");
		/* only destinations[0] counts */
		{
			uint8_t a[96], b[96];
			int an = state_dest(a, 0, 0, "Via"), bn = state_dest(b, 1, 180000, "Charger");

			memcpy(buf, a, (size_t)an);
			memcpy(buf + an, b, (size_t)bn);
			call(MSG_STATE, buf, an + bn);
			call(MSG_POSITION, both, n2);
			expect(!(g_trip_units & CHARGER_BIT), "only the first destination counts");
			memcpy(buf, b, (size_t)bn);
			memcpy(buf + bn, a, (size_t)an);
			call(MSG_STATE, buf, an + bn);
			call(MSG_POSITION, both, n2);
			expect(g_trip_units & CHARGER_BIT, "a charger first, then a stop");
		}
	}

	if (g_fail) {
		fprintf(stderr, "nav bridge host tests failed\n");
		return 1;
	}
	printf("nav bridge host tests ok\n");
	return 0;
}
#endif
