import 'dart:async';

import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/network/http.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/log.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/widgets/empty.dart';
import 'package:haka_comic/widgets/ui_image.dart';
import 'package:pool/pool.dart';

const _extraRecommendComicLimit = 10;
const _extraRecommendComicConcurrency = 3;

typedef ExtraRecommendComicIdsFetcher =
    Future<ExtraRecommendComicIdsResponse> Function(
      ExtraRecommendComicPayload payload,
    );
typedef ComicDetailsFetcher = Future<ComicDetailsResponse> Function(String id);

Stream<ExtraRecommendComic> streamExtraRecommendComics(
  String id, {
  int limit = _extraRecommendComicLimit,
  int concurrency = _extraRecommendComicConcurrency,
  ExtraRecommendComicIdsFetcher fetchIds = fetchExtraRecommendComicIds,
  ComicDetailsFetcher fetchDetails = fetchComicDetails,
}) {
  var isCancelled = false;
  late final StreamController<ExtraRecommendComic> controller;

  controller = StreamController<ExtraRecommendComic>(
    onListen: () {
      () async {
        final safeConcurrency = concurrency < 1 ? 1 : concurrency;
        final pool = Pool(safeConcurrency);
        try {
          final response = await fetchIds(
            ExtraRecommendComicPayload(id: id, limit: limit),
          );
          final tasks = response.recommendations.map((comicId) {
            return pool.withResource(() async {
              try {
                final details = await fetchDetails(comicId);
                final comic = details.comic;
                if (isCancelled || controller.isClosed) return;
                controller.add(
                  ExtraRecommendComic(
                    id: comic.id,
                    title: comic.title,
                    pic: comic.thumb.url,
                    cacheKey: comic.thumb.cacheKey,
                  ),
                );
              } catch (_) {
                // Ignore a failed detail request so the rest can keep loading.
              }
            });
          }).toList();
          await Future.wait(tasks);
        } catch (_) {
          // Ignore extra recommendation failures; official recommendations still render.
        } finally {
          await pool.close();
          if (!controller.isClosed) {
            await controller.close();
          }
        }
      }();
    },
    onCancel: () {
      isCancelled = true;
    },
  );

  return controller.stream;
}

class Recommendation extends StatefulWidget {
  const Recommendation({super.key, required this.id});

  final String id;

  @override
  State<Recommendation> createState() => _RecommendationState();
}

class _RecommendationState extends State<Recommendation> with RequestMixin {
  final List<ExtraRecommendComic> _comics = [];
  StreamSubscription<ExtraRecommendComic>? _extraRecommendationSubscription;

  late final handler = fetchComicRecommendation.useRequest(
    defaultParams: widget.id,
    onSuccess: (data, _) {
      Log.i('Fetch recommendation success', data.toString());
      _comics.addAll(
        data.comics
            .map(
              (e) => ExtraRecommendComic(
                id: e.id,
                title: e.title,
                pic: e.thumb.url,
                cacheKey: e.thumb.cacheKey,
              ),
            )
            .toList(),
      );
    },
    onError: (e, _) {
      Log.e('Fetch recommendation error', error: e);
    },
  );

  @override
  void initState() {
    super.initState();
    _loadExtraRecommendations();
  }

  @override
  void dispose() {
    _extraRecommendationSubscription?.cancel();
    super.dispose();
  }

  @override
  List<RequestHandler> registerHandler() => [handler];

  void _loadExtraRecommendations() {
    _extraRecommendationSubscription?.cancel();
    _extraRecommendationSubscription = streamExtraRecommendComics(widget.id)
        .listen((comic) {
          if (!mounted) return;
          Log.i('Fetch extra recommendation success', comic.toString());
          setState(() {
            _comics.add(comic);
          });
        });
  }

  @override
  Widget build(BuildContext context) {
    return SizedBox(
      height: 192,
      width: double.infinity,
      child: Builder(
        builder: (context) {
          if (handler.state case Loading()) {
            return const MiuixLoadingView();
          }

          if (handler.state case Error()) {
            final colors = context.miuixColors;
            return Center(
              child: MiuixIconButton(
                onPressed: handler.refresh,
                child: MiuixIcon(
                  vector: AppIcons.refresh,
                  size: 22,
                  tint: colors.onSurface,
                  contentDescription: '刷新推荐',
                ),
              ),
            );
          }

          return _buildRecommendations(context);
        },
      ),
    );
  }

  Widget _buildRecommendations(BuildContext context) {
    if (_comics.isEmpty) return const Empty(height: 192);

    final text = context.miuixText;
    final colors = context.miuixColors;
    return ListView.separated(
      scrollDirection: Axis.horizontal,
      itemCount: _comics.length,
      separatorBuilder: (context, index) => const SizedBox(width: 10),
      itemBuilder: (context, index) {
        final item = _comics[index];
        return MiuixCard(
          cornerRadius: HkLayout.cardRadius,
          onPressed: () => context.push('/details/${item.id}'),
          feedbackType: MiuixPressFeedbackType.sink,
          insideMargin: EdgeInsets.zero,
          child: SizedBox(
            width: 108,
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                UiImage(
                  borderRadius: BorderRadius.circular(HkLayout.cardRadius),
                  shape: BoxShape.rectangle,
                  url: item.pic,
                  cacheKey: item.cacheKey,
                  width: 108,
                  height: 136,
                ),
                Padding(
                  padding: const EdgeInsets.fromLTRB(9, 7, 9, 9),
                  child: MiuixText(
                    item.title,
                    maxLines: 2,
                    overflow: TextOverflow.ellipsis,
                    style: text.footnote1.copyWith(
                      color: colors.onSurface,
                      height: 1.25,
                    ),
                  ),
                ),
              ],
            ),
          ),
        );
      },
    );
  }
}
