from io import BytesIO
from uuid import uuid4

from django import forms
from django.core.files.uploadedfile import SimpleUploadedFile
from PIL import Image, ImageOps

from .models import Article


class CreateArticle(forms.ModelForm):
    class Meta:
        model = Article
        fields = ['title', 'body', 'slug', 'thumb']

    def clean_thumb(self):
        image = self.cleaned_data.get('thumb')
        if not image or 'thumb' not in self.files:
            return image
        if image.size > 5 * 1024 * 1024:
            raise forms.ValidationError('The upload must be 5 MB or smaller.')
        try:
            image.file.seek(0)
            with Image.open(image.file) as source:
                if source.format not in {'JPEG', 'PNG', 'GIF', 'WEBP'} or source.width * source.height > 8_000_000:
                    raise forms.ValidationError('Upload a JPEG, PNG, GIF or WebP under 8 megapixels.')
                clean = ImageOps.exif_transpose(source).convert('RGB')
                clean.thumbnail((1600, 1600))
                output = BytesIO()
                clean.save(output, format='JPEG', quality=85)
        except (OSError, ValueError, Image.DecompressionBombError) as error:
            raise forms.ValidationError('Could not read the image.') from error
        return SimpleUploadedFile(f'{uuid4().hex}.jpg', output.getvalue(), content_type='image/jpeg')
