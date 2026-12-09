from io import BytesIO

from django.contrib.auth import get_user_model
from django.core.files.uploadedfile import SimpleUploadedFile
from django.test import TestCase
from django.urls import reverse
from PIL import Image

from .models import Article


class ArticleSecurityTests(TestCase):
    @classmethod
    def setUpTestData(cls):
        cls.user = get_user_model().objects.create_user('writer', password='synthetic-writer-password')
        cls.other = get_user_model().objects.create_user('reader', password='synthetic-reader-password')
        Article.objects.create(title="Baker's pie", body='A real recipe', slug='pie', author=cls.user)
        Article.objects.create(title='Cake', body='Chocolate', slug='cake', author=cls.user)

    def test_search_treats_ordinary_apostrophe_as_text_and_discards_old_cookie(self):
        self.client.cookies['search_cookie'] = 'obsolete-format'
        response = self.client.post(reverse('articles:search'), {'query': "Baker's"})
        self.assertEqual(list(response.context['results'].values_list('slug', flat=True)), ['pie'])
        self.assertEqual(response.cookies['search_cookie']['max-age'], 0)
        self.assertEqual(self.client.get(reverse('articles:search')).status_code, 200)

    def test_share_requires_session_and_always_uses_authenticated_author(self):
        url = reverse('articles:share')
        post = {'title': 'New recipe', 'body': 'Filling', 'slug': 'new-recipe', 'author': self.other.pk}
        self.assertRedirects(self.client.post(url, post), reverse('accounts:login') + '?next=' + url)
        self.assertFalse(Article.objects.filter(slug='new-recipe').exists())
        self.client.force_login(self.user)
        self.assertRedirects(self.client.post(url, post), reverse('articles:home'))
        self.assertEqual(Article.objects.get(slug='new-recipe').author, self.user)

    def test_uploaded_image_is_reencoded_with_managed_name(self):
        original = BytesIO()
        Image.new('RGB', (8, 8)).save(original, format='PNG')
        self.client.force_login(self.user)
        upload = SimpleUploadedFile('user-picked.png', original.getvalue(), content_type='image/png')
        with self.settings(STORAGES={
            'default': {'BACKEND': 'django.core.files.storage.InMemoryStorage'},
            'staticfiles': {'BACKEND': 'django.contrib.staticfiles.storage.StaticFilesStorage'},
        }):
            response = self.client.post(reverse('articles:share'), {
                'title': 'Photo', 'body': 'Recipe', 'slug': 'photo', 'thumb': upload,
            })
            self.assertRedirects(response, reverse('articles:home'))
            article = Article.objects.get(slug='photo')
            self.assertRegex(article.thumb.name, r'^[0-9a-f]{32}\.jpg$')
            result = self.client.get(article.thumb.url)
            self.assertEqual(result['Content-Type'], 'image/jpeg')
            self.assertEqual(result['X-Content-Type-Options'], 'nosniff')
            with Image.open(BytesIO(b''.join(result.streaming_content))) as photo:
                self.assertEqual(photo.format, 'JPEG')

    def test_missing_article_is_404(self):
        self.assertEqual(self.client.get(reverse('articles:detail', args=['missing'])).status_code, 404)
