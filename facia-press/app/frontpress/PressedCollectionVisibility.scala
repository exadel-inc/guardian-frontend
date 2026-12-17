package frontpress

import conf.Configuration
import model.PressedCollectionVersions
import model.facia.PressedCollection
import com.gu.facia.client.models.{AnyPlatform, WebCollection}

case class PressedCollectionVisibility(pressedCollection: PressedCollection, visible: Int) {
  def withVisible(visible: Int): PressedCollectionVisibility = copy(visible = visible)
  def withoutTrailTextOnTail: PressedCollectionVisibility =
    copy(pressedCollection = pressedCollection.withoutTrailTextOnTail)
  // Must be applied after deduplication, otherwise removed duplicates leave containers short of stories
  def withStoryCap: PressedCollectionVisibility = {
    val curated = pressedCollection.curated
    val backfill = pressedCollection.backfill
    val storyCount =
      PressedCollectionVisibility.maxStoryCount(
        pressedCollection.config.collectionType,
        curated.length + backfill.length,
      )
    val trimmedCurated = curated.take(storyCount)
    val trimmedBackfill = backfill.take(storyCount - trimmedCurated.length)
    copy(pressedCollection = pressedCollection.copy(curated = trimmedCurated, backfill = trimmedBackfill))
  }
  lazy val pressedCollectionVersions: PressedCollectionVersions = {
    PressedCollectionVersions(
      pressedCollection.lite(visible).withDefaultBoostLevels,
      pressedCollection.full(visible).withDefaultBoostLevels,
      pressedCollection.adFree.lite(visible).withDefaultBoostLevels,
      pressedCollection.adFree.full(visible).withDefaultBoostLevels,
    )
  }
}

object PressedCollectionVisibility {
  def maxStoryCount(collectionType: String, storyCountTotal: Int): Int = collectionType match {
    // nav/list stories should never be capped
    case "nav/list" => storyCountTotal
    // other container types should be capped at a maximum number of stories set in the app config
    case _ => Math.min(Configuration.facia.collectionCap, storyCountTotal)
  }

  def isWebCollection(c: PressedCollectionVisibility): Boolean =
    c.pressedCollection.config.platform.isEmpty ||
      c.pressedCollection.config.platform.contains(AnyPlatform) ||
      c.pressedCollection.config.platform.contains(WebCollection)
}
