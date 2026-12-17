package frontpress

import helpers.FaciaTestData
import model.facia.PressedCollection
import com.gu.facia.client.models.{AnyPlatform, AppCollection, CollectionPlatform, WebCollection}
import org.scalatest.flatspec.AnyFlatSpec
import org.scalatest.matchers.should.Matchers
import testdata.FaciaPressDeduplicationTestData

class PressedCollectionVisibilityTest
    extends AnyFlatSpec
    with Matchers
    with FaciaTestData
    with FaciaPressDeduplicationTestData {

  trait PressedCollectionVisibilityScope {
    val collections: List[PressedCollection] = ukFaciaPage.collections.map { collection =>
      collection.copy(curated = collection.curated.take(5))
    }
    val pressedCollection: PressedCollection = collections.head
  }

  it should "identify web collections" in new PressedCollectionVisibilityScope {
    def withPlatform(platform: CollectionPlatform): PressedCollectionVisibility =
      PressedCollectionVisibility(
        pressedCollection = pressedCollection.copy(config = pressedCollection.config.copy(platform = Some(platform))),
        3,
      )
    PressedCollectionVisibility.isWebCollection(withPlatform(AppCollection)) should be(false)
    PressedCollectionVisibility.isWebCollection(withPlatform(WebCollection)) should be(true)
    PressedCollectionVisibility.isWebCollection(withPlatform(AnyPlatform)) should be(true)
  }

  it should "cap the number of stories after deduplication" in {
    val cap = conf.Configuration.facia.collectionCap
    def stories(prefix: String, n: Int) = (1 to n).map(i => pressedContentFromId(s"$prefix$i")).toList
    val curated = stories("curated", 2)
    val duplicates = stories("duplicate", 3)
    val backfill = stories("backfill", cap)

    val upper = PressedCollectionVisibility(collectionFromCuratedAndBackfilled(duplicates, Nil), 3)
    val lower = PressedCollectionVisibility(collectionFromCuratedAndBackfilled(curated, duplicates ++ backfill), 3)

    val capped = PressedCollectionDeduplication.deduplication(List(upper, lower)).map(_.withStoryCap)

    capped(1).pressedCollection.curated shouldBe curated
    capped(1).pressedCollection.backfill shouldBe backfill.take(cap - curated.length)
  }

  it should "not cap nav/list collections" in {
    val cap = conf.Configuration.facia.collectionCap
    val stories = (1 to cap + 5).map(i => pressedContentFromId(s"link$i")).toList
    val collection = collectionFromCuratedAndBackfilled(stories, Nil)
    val navList = collection.copy(config = collection.config.copy(collectionType = "nav/list"))

    PressedCollectionVisibility(navList, 3).withStoryCap.pressedCollection.curated shouldBe stories
  }
}
