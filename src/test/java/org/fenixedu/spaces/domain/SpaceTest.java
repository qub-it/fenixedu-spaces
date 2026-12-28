package org.fenixedu.spaces.domain;

import java.util.stream.Collectors;

import org.fenixedu.spaces.ui.InformationBean;
import org.joda.time.DateTime;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.FenixFrameworkRunner;

@RunWith(FenixFrameworkRunner.class)
public class SpaceTest {

    private Information createInformation(DateTime validFrom, DateTime validUntil) {
        Information info = new Information();

        info.setValidFrom(validFrom);
        info.setValidUntil(validUntil);

        return info;
    }

    @Test
    public void testActiveSpace_shouldReturnTrue() {
        Space space = new Space(createInformation(DateTime.now().minusYears(1), DateTime.now().plusYears(1)));

        Assert.assertTrue(space.isActive());
    }

    @Test
    public void testDeletedSpace_shouldReturnFalse() {
        Space space = new Space(createInformation(DateTime.now().minusYears(1), DateTime.now().plusYears(1)));

        space.delete();

        Assert.assertFalse(space.isActive());
    }

    @Test
    public void testExpiredInformation_shouldReturnFalse() {
        Space space = new Space(createInformation(DateTime.now().minusYears(2), DateTime.now().minusYears(1)));

        Assert.assertFalse(space.isActive());
    }

    @Test
    public void testFutureInformation_shouldReturnFalse() {
        Space space = new Space(createInformation(DateTime.now().plusYears(1), DateTime.now().plusYears(2)));

        Assert.assertFalse(space.isActive());
    }

    // Editing the validity of a space: dates are days relative to today, at midnight (as sent by the UI)

    private static DateTime day(Integer offset) {
        return offset == null ? null : DateTime.now().withTimeAtStartOfDay().plusDays(offset);
    }

    private Space createSpace(Integer validFrom, Integer validUntil) {
        return new Space(createInformation(day(validFrom), day(validUntil)));
    }

    private void edit(Space space, Integer validFrom, Integer validUntil) {
        InformationBean bean = space.bean();
        bean.setValidFrom(day(validFrom));
        bean.setValidUntil(day(validUntil));
        space.bean(bean);
    }

    private static String period(Integer validFrom, Integer validUntil) {
        return format(day(validFrom), day(validUntil));
    }

    private static String format(DateTime validFrom, DateTime validUntil) {
        return validFrom.toString("yyyy-MM-dd") + " -> " + (validUntil == null ? "open" : validUntil.toString("yyyy-MM-dd"));
    }

    private void assertShown(Space space, Integer validFrom, Integer validUntil) {
        InformationBean bean = space.bean();
        Assert.assertEquals("information shown to the user", period(validFrom, validUntil),
                format(bean.getValidFrom(), bean.getValidUntil()));
    }

    private void assertTimeline(Space space, String... periods) {
        Assert.assertEquals("timeline", String.join(", ", periods), space.timeline().stream()
                .map(bean -> format(bean.getValidFrom(), bean.getValidUntil())).collect(Collectors.joining(", ")));
    }

    @Test
    public void testShortenValidUntilToPast_shouldEndSpace() {
        Space space = createSpace(-5, 3);

        edit(space, -5, -2);

        assertShown(space, -5, -2);
        assertTimeline(space, period(-5, -2));
        Assert.assertFalse(space.isActive());
    }

    @Test
    public void testShortenValidUntilToToday_shouldEndSpace() {
        Space space = createSpace(-5, 3);

        edit(space, -5, 0);

        assertShown(space, -5, 0);
        assertTimeline(space, period(-5, 0));
        Assert.assertFalse(space.isActive());
    }

    @Test
    public void testShortenValidUntilToFuture_shouldNotKeepRemainder() {
        Space space = createSpace(-5, 3);

        edit(space, -5, 2);

        assertShown(space, -5, 2);
        assertTimeline(space, period(-5, 2));
        Assert.assertTrue(space.isActive());
    }

    @Test
    public void testSetValidUntilOnOpenEndedSpace_shouldEndSpace() {
        Space space = createSpace(-5, null);

        edit(space, -5, -2);

        assertShown(space, -5, -2);
        assertTimeline(space, period(-5, -2));
        Assert.assertFalse(space.isActive());
    }

    @Test
    public void testMoveBothDatesEarlier_shouldNotKeepRemainder() {
        Space space = createSpace(-5, 3);

        edit(space, -8, -2);

        assertShown(space, -8, -2);
        assertTimeline(space, period(-8, -2));
    }

    @Test
    public void testExtendValidUntil_shouldKeepNewInformation() {
        Space space = createSpace(-5, -2);

        edit(space, -5, 3);

        assertShown(space, -5, 3);
        assertTimeline(space, period(-5, 3));
        Assert.assertTrue(space.isActive());
    }

    @Test
    public void testShortenAndExtendRepeatedly_shouldKeepSinglePeriod() {
        Space space = createSpace(-5, 3);

        edit(space, -5, -2);
        edit(space, -5, 3);
        edit(space, -5, 0);
        edit(space, -5, 3);

        assertShown(space, -5, 3);
        assertTimeline(space, period(-5, 3));
    }

    @Test
    public void testShortenValidUntil_shouldPreserveFuturePeriod() {
        Space space = createSpace(-5, 3);
        edit(space, 3, 10);

        edit(space, -5, 2);

        assertShown(space, -5, 2);
        assertTimeline(space, period(-5, 2), period(3, 10));
    }

    @Test
    public void testShortenValidUntil_shouldPreserveOpenEndedFuturePeriod() {
        Space space = createSpace(-5, 3);
        edit(space, 3, null);

        edit(space, -5, 2);

        assertShown(space, -5, 2);
        assertTimeline(space, period(-5, 2), period(3, null));
    }

    @Test
    public void testExtendValidUntilIntoFuturePeriod_shouldPreserveItsRemainder() {
        Space space = createSpace(-5, 3);
        edit(space, 3, 10);

        edit(space, -5, 5);

        assertShown(space, -5, 5);
        assertTimeline(space, period(-5, 5), period(5, 10));
    }

    @Test
    public void testMoveValidFromLater_shouldPreservePastPeriods() {
        Space space = createSpace(-20, -10);
        edit(space, -10, 3);

        edit(space, -5, 3);

        assertShown(space, -5, 3);
        assertTimeline(space, period(-20, -10), period(-10, -5), period(-5, 3));
    }
}
