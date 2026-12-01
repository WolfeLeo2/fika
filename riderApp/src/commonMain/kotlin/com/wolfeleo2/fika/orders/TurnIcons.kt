package com.wolfeleo2.fika.orders

import io.github.wolfeleo2.solaricons.SolarIcons
import io.github.wolfeleo2.solaricons.bold.ArrowLeft
import io.github.wolfeleo2.solaricons.bold.ArrowLeftDown
import io.github.wolfeleo2.solaricons.bold.ArrowLeftUp
import io.github.wolfeleo2.solaricons.bold.ArrowRight
import io.github.wolfeleo2.solaricons.bold.ArrowRightDown
import io.github.wolfeleo2.solaricons.bold.ArrowRightUp
import io.github.wolfeleo2.solaricons.bold.ArrowUp
import io.github.wolfeleo2.solaricons.bold.Flag
import io.github.wolfeleo2.solaricons.bold.Restart
import io.github.wolfeleo2.solaricons.bold.RoundArrowLeftDown
import io.github.wolfeleo2.solaricons.bold.RoundArrowRightDown
import io.github.wolfeleo2.solaricons.bold.RoundArrowUp
import io.github.wolfeleo2.solaricons.core.SolarIcon
import com.wolfeleo2.fika.tracking.TurnKind
import io.github.wolfeleo2.solaricons.linear.ArrowLeft
import io.github.wolfeleo2.solaricons.linear.ArrowLeftDown
import io.github.wolfeleo2.solaricons.linear.ArrowLeftUp
import io.github.wolfeleo2.solaricons.linear.ArrowRight
import io.github.wolfeleo2.solaricons.linear.ArrowRightDown
import io.github.wolfeleo2.solaricons.linear.ArrowRightUp
import io.github.wolfeleo2.solaricons.linear.ArrowUp
import io.github.wolfeleo2.solaricons.linear.Flag
import io.github.wolfeleo2.solaricons.linear.Restart
import io.github.wolfeleo2.solaricons.linear.RoundArrowLeftDown
import io.github.wolfeleo2.solaricons.linear.RoundArrowRightDown
import io.github.wolfeleo2.solaricons.linear.RoundArrowUp

/** The arrow drawn in the navigation banner for a maneuver. Bold (edit, changed it to linear to support a more google maps icon look/phosphoricon look) weight so it reads at a glance on a moving bike. */
internal fun TurnKind.icon(): SolarIcon = when (this) {
    TurnKind.Depart, TurnKind.Straight, TurnKind.Other -> SolarIcons.Linear.ArrowUp
    TurnKind.SlightLeft, TurnKind.ForkLeft -> SolarIcons.Linear.ArrowLeftUp
    TurnKind.SlightRight, TurnKind.ForkRight -> SolarIcons.Linear.ArrowRightUp
    TurnKind.Left -> SolarIcons.Linear.ArrowLeft
    TurnKind.Right -> SolarIcons.Linear.ArrowRight
    TurnKind.SharpLeft -> SolarIcons.Linear.ArrowLeftDown
    TurnKind.SharpRight -> SolarIcons.Linear.ArrowRightDown
    TurnKind.UTurnLeft -> SolarIcons.Linear.RoundArrowLeftDown
    TurnKind.UTurnRight -> SolarIcons.Linear.RoundArrowRightDown
    TurnKind.Merge -> SolarIcons.Linear.RoundArrowUp
    TurnKind.RoundaboutClockwise, TurnKind.RoundaboutCounterclockwise -> SolarIcons.Linear.Restart
    TurnKind.Arrive -> SolarIcons.Linear.Flag
}
